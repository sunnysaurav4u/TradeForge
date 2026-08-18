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
        String idempotencyKey,
        OrderSide side,
        OrderType orderType,
        long quantity,
        long filledQuantity,
        long remainingQuantity,
        BigDecimal limitPrice,
        BigDecimal executedPrice,
        BigDecimal reservedCash,
        OrderStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant cancelledAt
) {
    public static TradeOrderResponse from(TradeOrder order) {
        return new TradeOrderResponse(
                order.getOrderId(),
                order.getUserId(),
                order.getSymbol(),
                order.getIdempotencyKey(),
                order.getSide(),
                order.getOrderType(),
                order.getQuantity(),
                order.getFilledQuantity(),
                order.getRemainingQuantity(),
                order.getLimitPrice(),
                order.getExecutedPrice(),
                order.getReservedCash(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getCancelledAt()
        );
    }
}
