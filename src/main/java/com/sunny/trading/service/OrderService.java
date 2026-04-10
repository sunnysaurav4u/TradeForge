package com.sunny.trading.service;

import com.sunny.trading.api.request.PlaceOrderRequest;
import com.sunny.trading.domain.MarketPrice;
import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.OrderType;
import com.sunny.trading.domain.TradeOrder;
import com.sunny.trading.repository.HoldingRepository;
import com.sunny.trading.repository.TradeOrderRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {
    private final TradeOrderRepository tradeOrderRepository;
    private final HoldingRepository holdingRepository;
    private final UserAccountService userAccountService;
    private final InstrumentService instrumentService;
    private final MarketDataService marketDataService;
    private final PortfolioService portfolioService;
    private final WalletService walletService;

    public OrderService(
            TradeOrderRepository tradeOrderRepository,
            HoldingRepository holdingRepository,
            UserAccountService userAccountService,
            InstrumentService instrumentService,
            MarketDataService marketDataService,
            PortfolioService portfolioService,
            WalletService walletService
    ) {
        this.tradeOrderRepository = tradeOrderRepository;
        this.holdingRepository = holdingRepository;
        this.userAccountService = userAccountService;
        this.instrumentService = instrumentService;
        this.marketDataService = marketDataService;
        this.portfolioService = portfolioService;
        this.walletService = walletService;
    }

    @Transactional
    public TradeOrder place(PlaceOrderRequest request) {
        userAccountService.get(request.userId());
        instrumentService.get(request.symbol());
        validateLimitOrder(request);

        TradeOrder order = new TradeOrder(
                request.userId(),
                request.symbol(),
                request.side(),
                request.orderType(),
                request.quantity(),
                request.limitPrice()
        );

        MarketPrice marketPrice = marketDataService.get(request.symbol());
        if (request.side() == OrderSide.SELL) {
            validateSellQuantity(request);
        }

        BigDecimal executionPrice = request.orderType() == OrderType.MARKET
                ? marketPrice.getLastTradedPrice()
                : request.limitPrice();
        order.execute(executionPrice);
        TradeOrder savedOrder = tradeOrderRepository.save(order);
        BigDecimal orderValue = executionPrice.multiply(BigDecimal.valueOf(request.quantity()));
        if (request.side() == OrderSide.BUY) {
            walletService.debitForBuyOrder(request.userId(), orderValue, savedOrder.getOrderId());
        }
        portfolioService.applyExecutedOrder(savedOrder);
        if (request.side() == OrderSide.SELL) {
            walletService.creditForSellOrder(request.userId(), orderValue, savedOrder.getOrderId());
        }
        return savedOrder;
    }

    public List<TradeOrder> listByUser(String userId) {
        return tradeOrderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private void validateLimitOrder(PlaceOrderRequest request) {
        if (request.orderType() == OrderType.LIMIT && request.limitPrice() == null) {
            throw new IllegalArgumentException("Limit price is required for LIMIT orders");
        }
    }

    private void validateSellQuantity(PlaceOrderRequest request) {
        long availableQuantity = holdingRepository.findByUserIdAndSymbol(request.userId(), request.symbol())
                .map(holding -> holding.getQuantity())
                .orElse(0L);
        if (availableQuantity < request.quantity()) {
            throw new IllegalArgumentException("Insufficient holdings to sell " + request.symbol());
        }
    }
}
