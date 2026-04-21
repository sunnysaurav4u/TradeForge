package com.sunny.trading.service;

import com.sunny.trading.domain.Holding;
import com.sunny.trading.domain.MarketPrice;
import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.TradeOrder;
import com.sunny.trading.api.response.HoldingResponse;
import com.sunny.trading.repository.HoldingRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PortfolioService {
    private final HoldingRepository holdingRepository;
    private final MarketDataService marketDataService;

    public PortfolioService(HoldingRepository holdingRepository, MarketDataService marketDataService) {
        this.holdingRepository = holdingRepository;
        this.marketDataService = marketDataService;
    }

    public void applyExecutedOrder(TradeOrder order) {
        applyExecutedOrder(order, order.getQuantity());
    }

    public void applyExecutedOrder(TradeOrder order, long executedQuantity) {
        Holding holding = holdingRepository.findByUserIdAndSymbol(order.getUserId(), order.getSymbol())
                .orElseGet(() -> new Holding(order.getUserId(), order.getSymbol(), 0, order.getExecutedPrice()));

        if (order.getSide() == OrderSide.BUY) {
            holding.add(executedQuantity, order.getExecutedPrice());
        } else {
            holding.reduce(executedQuantity, order.getExecutedPrice());
        }

        holdingRepository.save(holding);
    }

    public List<HoldingResponse> listByUser(String userId) {
        return holdingRepository.findByUserId(userId).stream()
                .map(this::toHoldingResponse)
                .toList();
    }

    private HoldingResponse toHoldingResponse(Holding holding) {
        BigDecimal currentMarketPrice = resolveCurrentMarketPrice(holding.getSymbol());
        BigDecimal marketValue = currentMarketPrice == null
                ? null
                : currentMarketPrice.multiply(BigDecimal.valueOf(holding.getQuantity()));
        BigDecimal costBasis = holding.getAveragePrice().multiply(BigDecimal.valueOf(holding.getQuantity()));
        BigDecimal unrealizedPnl = currentMarketPrice == null
                ? null
                : marketValue.subtract(costBasis);
        BigDecimal totalPnl = unrealizedPnl == null
                ? holding.getRealizedPnl()
                : holding.getRealizedPnl().add(unrealizedPnl);

        return HoldingResponse.from(
                holding,
                currentMarketPrice,
                marketValue,
                unrealizedPnl,
                totalPnl
        );
    }

    private BigDecimal resolveCurrentMarketPrice(String symbol) {
        try {
            MarketPrice marketPrice = marketDataService.get(symbol);
            return marketPrice.getLastTradedPrice();
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
