package com.sunny.trading.api.response;

import com.sunny.trading.domain.OrderSide;
import com.sunny.trading.domain.OrderStatus;
import com.sunny.trading.domain.OrderType;
import com.sunny.trading.domain.TradeOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TradeOrderResponse(
        UUID orderId,
        String userId,
        String symbol,
        OrderSide side,
        OrderType orderType,
        long quantity,
        BigDecimal limitPrice,
        BigDecimal executedPrice,
        OrderStatus status,
        Instant createdAt
) {
    public static TradeOrderResponse from(TradeOrder order) {
        return new TradeOrderResponse(
                order.getOrderId(),
                order.getUserId(),
                order.getSymbol(),
                order.getSide(),
                order.getOrderType(),
                order.getQuantity(),
                order.getLimitPrice(),
                order.getExecutedPrice(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}
