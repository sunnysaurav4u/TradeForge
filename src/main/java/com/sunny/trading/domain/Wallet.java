package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
@Table(name = "wallets")
public class Wallet {
    @Id
    private String userId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal availableCash;

    @Version
    private long version;

    protected Wallet() {
    }

    public Wallet(String userId, BigDecimal availableCash) {
        this.userId = userId;
        this.availableCash = availableCash;
    }

    public void credit(BigDecimal amount) {
        this.availableCash = availableCash.add(amount);
    }

    public void debit(BigDecimal amount) {
        if (availableCash.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient cash balance");
        }
        this.availableCash = availableCash.subtract(amount);
    }

    public String getUserId() {
        return userId;
    }

    public BigDecimal getAvailableCash() {
        return availableCash;
    }

    public long getVersion() {
        return version;
    }
}
