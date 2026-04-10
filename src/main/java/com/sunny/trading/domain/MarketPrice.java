package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "market_prices")
public class MarketPrice {
    @Id
    private String symbol;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal lastTradedPrice;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal dayHigh;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal dayLow;

    @Column(nullable = false)
    private long volume;

    @Column(nullable = false)
    private Instant updatedAt;

    protected MarketPrice() {
    }

    public MarketPrice(String symbol, BigDecimal lastTradedPrice, BigDecimal dayHigh, BigDecimal dayLow, long volume, Instant updatedAt) {
        this.symbol = symbol;
        this.lastTradedPrice = lastTradedPrice;
        this.dayHigh = dayHigh;
        this.dayLow = dayLow;
        this.volume = volume;
        this.updatedAt = updatedAt;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getLastTradedPrice() {
        return lastTradedPrice;
    }

    public BigDecimal getDayHigh() {
        return dayHigh;
    }

    public BigDecimal getDayLow() {
        return dayLow;
    }

    public long getVolume() {
        return volume;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
