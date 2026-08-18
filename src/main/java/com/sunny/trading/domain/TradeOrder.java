package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "trade_orders",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_trade_orders_user_id_idempotency_key", columnNames = {"user_id", "idempotency_key"})
        }
)
public class TradeOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID orderId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderSide side;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderType orderType;

    @Column(nullable = false)
    private long quantity;

    @Column(precision = 19, scale = 4)
    private BigDecimal limitPrice;

    @Column(precision = 19, scale = 4)
    private BigDecimal executedPrice;

    @Column(precision = 19, scale = 4)
    private BigDecimal reservedCash;

    @Column(nullable = false)
    private long filledQuantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Column
    private Instant cancelledAt;

    @Version
    private long version;

    protected TradeOrder() {
    }

    public TradeOrder(String userId, String symbol, String idempotencyKey, OrderSide side, OrderType orderType, long quantity, BigDecimal limitPrice) {
        this.userId = userId;
        this.symbol = symbol;
        this.idempotencyKey = idempotencyKey;
        this.side = side;
        this.orderType = orderType;
        this.quantity = quantity;
        this.limitPrice = limitPrice;
        this.status = OrderStatus.CREATED;
        this.filledQuantity = 0;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void markValidated() {
        this.status = OrderStatus.VALIDATED;
        this.updatedAt = Instant.now();
    }

    public void place(BigDecimal reservedCash) {
        this.reservedCash = reservedCash;
        this.status = OrderStatus.PLACED;
        this.updatedAt = Instant.now();
    }

    public void updateReservedCash(BigDecimal reservedCash) {
        this.reservedCash = reservedCash;
        this.updatedAt = Instant.now();
    }

    public void applyExecution(long executedQuantity, BigDecimal executionPrice) {
        if (status != OrderStatus.PLACED && status != OrderStatus.PARTIALLY_FILLED && status != OrderStatus.VALIDATED && status != OrderStatus.CREATED) {
            throw new IllegalArgumentException("Order is not in an executable state");
        }
        if (executedQuantity <= 0) {
            throw new IllegalArgumentException("Executed quantity must be positive");
        }
        if (filledQuantity + executedQuantity > quantity) {
            throw new IllegalArgumentException("Executed quantity exceeds remaining quantity");
        }

        long newFilledQuantity = filledQuantity + executedQuantity;
        if (filledQuantity == 0) {
            this.executedPrice = executionPrice;
        } else {
            BigDecimal previousValue = this.executedPrice.multiply(BigDecimal.valueOf(filledQuantity));
            BigDecimal newValue = executionPrice.multiply(BigDecimal.valueOf(executedQuantity));
            this.executedPrice = previousValue.add(newValue)
                    .divide(BigDecimal.valueOf(newFilledQuantity), 4, java.math.RoundingMode.HALF_UP);
        }
        this.filledQuantity = newFilledQuantity;
        this.status = newFilledQuantity == quantity ? OrderStatus.EXECUTED : OrderStatus.PARTIALLY_FILLED;
        this.updatedAt = Instant.now();
    }

    public void reject() {
        this.status = OrderStatus.REJECTED;
        this.updatedAt = Instant.now();
    }

    public void cancel() {
        if (status != OrderStatus.PLACED && status != OrderStatus.PARTIALLY_FILLED) {
            throw new IllegalArgumentException("Only open or partially filled orders can be cancelled");
        }
        this.reservedCash = BigDecimal.ZERO;
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = Instant.now();
        this.updatedAt = this.cancelledAt;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public String getUserId() {
        return userId;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public OrderSide getSide() {
        return side;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public long getQuantity() {
        return quantity;
    }

    public BigDecimal getLimitPrice() {
        return limitPrice;
    }

    public BigDecimal getExecutedPrice() {
        return executedPrice;
    }

    public BigDecimal getReservedCash() {
        return reservedCash;
    }

    public long getFilledQuantity() {
        return filledQuantity;
    }

    public long getRemainingQuantity() {
        return quantity - filledQuantity;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public long getVersion() {
        return version;
    }
}
