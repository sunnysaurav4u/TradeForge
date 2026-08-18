package com.sunny.trading.service;

import com.sunny.trading.api.request.PlaceOrderRequest;
import com.sunny.trading.api.request.ExecuteOrderRequest;
import com.sunny.trading.domain.MarketPrice;
import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.OrderStatus;
import com.sunny.trading.domain.OrderType;
import com.sunny.trading.domain.TradeOrder;
import com.sunny.trading.repository.HoldingRepository;
import com.sunny.trading.repository.TradeOrderRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {
    private final TradeOrderRepository tradeOrderRepository;
    private final HoldingRepository holdingRepository;
    private final UserAccountService userAccountService;
    private final InstrumentService instrumentService;
    private final MarketDataService marketDataService;
    private final PortfolioService portfolioService;
    private final WalletService walletService;
    private final OutboxService outboxService;

    public OrderService(
            TradeOrderRepository tradeOrderRepository,
            HoldingRepository holdingRepository,
            UserAccountService userAccountService,
            InstrumentService instrumentService,
            MarketDataService marketDataService,
            PortfolioService portfolioService,
            WalletService walletService,
            OutboxService outboxService
    ) {
        this.tradeOrderRepository = tradeOrderRepository;
        this.holdingRepository = holdingRepository;
        this.userAccountService = userAccountService;
        this.instrumentService = instrumentService;
        this.marketDataService = marketDataService;
        this.portfolioService = portfolioService;
        this.walletService = walletService;
        this.outboxService = outboxService;
    }

    @Transactional
    public TradeOrder place(PlaceOrderRequest request, String idempotencyKey) {
        String normalizedIdempotencyKey = normalizeIdempotencyKey(idempotencyKey);
        TradeOrder existingOrder = tradeOrderRepository.findByUserIdAndIdempotencyKey(request.userId(), normalizedIdempotencyKey)
                .orElse(null);
        if (existingOrder != null) {
            return existingOrder;
        }

        userAccountService.get(request.userId());
        instrumentService.get(request.symbol());
        validateLimitOrder(request);

        TradeOrder order = new TradeOrder(
                request.userId(),
                request.symbol(),
                normalizedIdempotencyKey,
                request.side(),
                request.orderType(),
                request.quantity(),
                request.limitPrice()
        );

        MarketPrice marketPrice = marketDataService.get(request.symbol());
        order.markValidated();
        if (request.side() == OrderSide.SELL) {
            validateSellQuantity(request);
        }

        if (shouldPlaceWithoutExecution(request, marketPrice)) {
            BigDecimal reservedCash = calculateReservedCash(request);
            order.place(reservedCash);
            TradeOrder savedOrder = tradeOrderRepository.save(order);
            recordOrderEvent(savedOrder, "ORDER_PLACED");
            if (request.side() == OrderSide.BUY && reservedCash.compareTo(BigDecimal.ZERO) > 0) {
                walletService.holdCashForOrder(request.userId(), reservedCash, savedOrder.getOrderId());
            }
            return savedOrder;
        }

        return executeOrder(order, marketPriceExecutionPrice(request, marketPrice));
    }

    public List<TradeOrder> listByUser(String userId) {
        return tradeOrderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public TradeOrder cancel(String userId, UUID orderId) {
        TradeOrder order = tradeOrderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        if (!order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Order does not belong to user: " + userId);
        }
        if (order.getSide() == OrderSide.BUY && order.getReservedCash() != null && order.getReservedCash().compareTo(BigDecimal.ZERO) > 0) {
            walletService.releaseHeldCashForOrder(userId, order.getReservedCash(), order.getOrderId());
        }
        order.cancel();
        TradeOrder savedOrder = tradeOrderRepository.save(order);
        recordOrderEvent(savedOrder, "ORDER_CANCELLED");
        return savedOrder;
    }

    @Transactional
    public TradeOrder executeOpenOrder(UUID orderId, ExecuteOrderRequest request) {
        TradeOrder order = tradeOrderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        if (order.getStatus() != OrderStatus.PLACED && order.getStatus() != OrderStatus.PARTIALLY_FILLED) {
            throw new IllegalArgumentException("Only open orders can be executed");
        }
        if (request.quantity() > order.getRemainingQuantity()) {
            throw new IllegalArgumentException("Execution quantity exceeds remaining quantity");
        }

        order.applyExecution(request.quantity(), request.executionPrice());
        TradeOrder savedOrder = tradeOrderRepository.save(order);
        BigDecimal executedValue = request.executionPrice().multiply(BigDecimal.valueOf(request.quantity()));

        if (order.getSide() == OrderSide.BUY) {
            handleBuyOrderExecution(savedOrder, request.quantity(), executedValue, request.executionPrice());
        } else {
            handleSellOrderExecution(savedOrder, request.quantity(), executedValue, request.executionPrice());
        }

        TradeOrder updatedOrder = tradeOrderRepository.save(savedOrder);
        recordOrderEvent(updatedOrder, "ORDER_EXECUTED");
        return updatedOrder;
    }

    private void validateLimitOrder(PlaceOrderRequest request) {
        if (request.orderType() == OrderType.LIMIT && request.limitPrice() == null) {
            throw new IllegalArgumentException("Limit price is required for LIMIT orders");
        }
    }

    private TradeOrder executeOrder(TradeOrder order, BigDecimal executionPrice) {
        order.applyExecution(order.getQuantity(), executionPrice);
        TradeOrder savedOrder = tradeOrderRepository.save(order);
        BigDecimal orderValue = executionPrice.multiply(BigDecimal.valueOf(order.getQuantity()));
        if (order.getSide() == OrderSide.BUY) {
            walletService.debitForBuyOrder(order.getUserId(), orderValue, savedOrder.getOrderId());
            portfolioService.applyExecutedOrder(savedOrder, order.getQuantity(), executionPrice);
        }
        if (order.getSide() == OrderSide.SELL) {
            portfolioService.applyExecutedOrder(savedOrder, order.getQuantity(), executionPrice);
            walletService.creditForSellOrder(order.getUserId(), orderValue, savedOrder.getOrderId());
        }
        recordOrderEvent(savedOrder, "ORDER_EXECUTED");
        return savedOrder;
    }

    private void handleBuyOrderExecution(TradeOrder order, long executedQuantity, BigDecimal executedValue, BigDecimal executionPrice) {
        if (order.getOrderType() == OrderType.LIMIT) {
            BigDecimal reservedSlice = order.getLimitPrice().multiply(BigDecimal.valueOf(executedQuantity));
            walletService.consumeHeldCashForOrder(order.getUserId(), executedValue, order.getOrderId());
            BigDecimal releaseAmount = reservedSlice.subtract(executedValue);
            if (releaseAmount.compareTo(BigDecimal.ZERO) > 0) {
                walletService.releaseHeldCashForOrder(order.getUserId(), releaseAmount, order.getOrderId());
            }
            BigDecimal remainingReservedCash = order.getReservedCash() == null
                    ? BigDecimal.ZERO
                    : order.getReservedCash().subtract(reservedSlice);
            if (remainingReservedCash.compareTo(BigDecimal.ZERO) < 0) {
                remainingReservedCash = BigDecimal.ZERO;
            }
            if (order.getRemainingQuantity() == 0 && remainingReservedCash.compareTo(BigDecimal.ZERO) > 0) {
                walletService.releaseHeldCashForOrder(order.getUserId(), remainingReservedCash, order.getOrderId());
                remainingReservedCash = BigDecimal.ZERO;
            }
            order.updateReservedCash(remainingReservedCash);
        } else {
            walletService.debitForBuyOrder(order.getUserId(), executedValue, order.getOrderId());
        }
        portfolioService.applyExecutedOrder(order, executedQuantity, executionPrice);
    }

    private void handleSellOrderExecution(TradeOrder order, long executedQuantity, BigDecimal executedValue, BigDecimal executionPrice) {
        portfolioService.applyExecutedOrder(order, executedQuantity, executionPrice);
        walletService.creditForSellOrder(order.getUserId(), executedValue, order.getOrderId());
    }

    private boolean shouldPlaceWithoutExecution(PlaceOrderRequest request, MarketPrice marketPrice) {
        if (request.orderType() == OrderType.MARKET) {
            return false;
        }

        BigDecimal marketPriceValue = marketPrice.getLastTradedPrice();
        if (request.side() == OrderSide.BUY) {
            return request.limitPrice().compareTo(marketPriceValue) < 0;
        }
        return request.limitPrice().compareTo(marketPriceValue) > 0;
    }

    private BigDecimal marketPriceExecutionPrice(PlaceOrderRequest request, MarketPrice marketPrice) {
        return request.orderType() == OrderType.MARKET
                ? marketPrice.getLastTradedPrice()
                : request.limitPrice();
    }

    private BigDecimal calculateReservedCash(PlaceOrderRequest request) {
        if (request.side() != OrderSide.BUY || request.orderType() != OrderType.LIMIT) {
            return BigDecimal.ZERO;
        }
        return request.limitPrice().multiply(BigDecimal.valueOf(request.quantity()));
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("X-Idempotency-Key header is required");
        }
        if (idempotencyKey.length() > 120) {
            throw new IllegalArgumentException("X-Idempotency-Key must be 120 characters or fewer");
        }
        return idempotencyKey.trim();
    }

    private void validateSellQuantity(PlaceOrderRequest request) {
        long availableQuantity = holdingRepository.findByUserIdAndSymbol(request.userId(), request.symbol())
                .map(holding -> holding.getQuantity())
                .orElse(0L);
        if (availableQuantity < request.quantity()) {
            throw new IllegalArgumentException("Insufficient holdings to sell " + request.symbol());
        }
    }

    private void recordOrderEvent(TradeOrder order, String eventType) {
        outboxService.record(
                "TRADE_ORDER",
                order.getOrderId().toString(),
                eventType,
                Map.ofEntries(
                        Map.entry("orderId", order.getOrderId().toString()),
                        Map.entry("userId", order.getUserId()),
                        Map.entry("symbol", order.getSymbol()),
                        Map.entry("side", order.getSide().name()),
                        Map.entry("orderType", order.getOrderType().name()),
                        Map.entry("quantity", order.getQuantity()),
                        Map.entry("filledQuantity", order.getFilledQuantity()),
                        Map.entry("remainingQuantity", order.getRemainingQuantity()),
                        Map.entry("status", order.getStatus().name()),
                        Map.entry("executedPrice", order.getExecutedPrice() == null ? "" : order.getExecutedPrice()),
                        Map.entry("reservedCash", order.getReservedCash() == null ? "" : order.getReservedCash())
                )
        );
    }
}
