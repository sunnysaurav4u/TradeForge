package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Entity
@Table(name = "holdings")
public class Holding {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID holdingId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private long quantity;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal averagePrice;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal realizedPnl;

    @Version
    private long version;

    protected Holding() {
    }

    public Holding(String userId, String symbol, long quantity, BigDecimal averagePrice) {
        this.userId = userId;
        this.symbol = symbol;
        this.quantity = quantity;
        this.averagePrice = averagePrice;
        this.realizedPnl = BigDecimal.ZERO;
    }

    public void add(long quantity, BigDecimal price) {
        if (this.quantity == 0) {
            this.averagePrice = price;
            this.quantity = quantity;
            return;
        }
        BigDecimal existingValue = averagePrice.multiply(BigDecimal.valueOf(this.quantity));
        BigDecimal addedValue = price.multiply(BigDecimal.valueOf(quantity));
        long newQuantity = this.quantity + quantity;
        this.averagePrice = existingValue.add(addedValue).divide(BigDecimal.valueOf(newQuantity), 4, RoundingMode.HALF_UP);
        this.quantity = newQuantity;
    }

    public void reduce(long quantity, BigDecimal sellPrice) {
        if (this.quantity < quantity) {
            throw new IllegalArgumentException("Insufficient holdings for symbol: " + symbol);
        }
        BigDecimal realizedForTrade = sellPrice.subtract(averagePrice).multiply(BigDecimal.valueOf(quantity));
        this.realizedPnl = realizedPnl.add(realizedForTrade);
        this.quantity -= quantity;
        if (this.quantity == 0) {
            this.averagePrice = BigDecimal.ZERO;
        }
    }

    public UUID getHoldingId() {
        return holdingId;
    }

    public String getUserId() {
        return userId;
    }

    public String getSymbol() {
        return symbol;
    }

    public long getQuantity() {
        return quantity;
    }

    public BigDecimal getAveragePrice() {
        return averagePrice;
    }

    public BigDecimal getRealizedPnl() {
        return realizedPnl;
    }

    public long getVersion() {
        return version;
    }
}
