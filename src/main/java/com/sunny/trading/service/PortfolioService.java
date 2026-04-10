package com.sunny.trading.service;

import com.sunny.trading.domain.Holding;
import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.TradeOrder;
import com.sunny.trading.repository.HoldingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PortfolioService {
    private final HoldingRepository holdingRepository;

    public PortfolioService(HoldingRepository holdingRepository) {
        this.holdingRepository = holdingRepository;
    }

    public void applyExecutedOrder(TradeOrder order) {
        Holding holding = holdingRepository.findByUserIdAndSymbol(order.getUserId(), order.getSymbol())
                .orElseGet(() -> new Holding(order.getUserId(), order.getSymbol(), 0, order.getExecutedPrice()));

        if (order.getSide() == OrderSide.BUY) {
            holding.add(order.getQuantity(), order.getExecutedPrice());
        } else {
            holding.reduce(order.getQuantity());
        }

        if (holding.getQuantity() == 0) {
            holdingRepository.delete(holding);
        } else {
            holdingRepository.save(holding);
        }
    }

    public List<Holding> listByUser(String userId) {
        return holdingRepository.findByUserId(userId);
    }
}
