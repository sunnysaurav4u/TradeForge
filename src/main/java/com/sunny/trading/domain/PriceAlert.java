package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "price_alerts")
public class PriceAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID alertId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertCondition condition;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal triggerPrice;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant createdAt;

    protected PriceAlert() {
    }

    public PriceAlert(String userId, String symbol, AlertCondition condition, BigDecimal triggerPrice) {
        this.userId = userId;
        this.symbol = symbol;
        this.condition = condition;
        this.triggerPrice = triggerPrice;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public boolean shouldTrigger(BigDecimal price) {
        return active && switch (condition) {
            case ABOVE -> price.compareTo(triggerPrice) >= 0;
            case BELOW -> price.compareTo(triggerPrice) <= 0;
        };
    }

    public void deactivate() {
        this.active = false;
    }

    public UUID getAlertId() {
        return alertId;
    }

    public String getUserId() {
        return userId;
    }

    public String getSymbol() {
        return symbol;
    }

    public AlertCondition getCondition() {
        return condition;
    }

    public BigDecimal getTriggerPrice() {
        return triggerPrice;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
