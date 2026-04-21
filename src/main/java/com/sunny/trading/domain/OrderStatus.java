package com.sunny.trading.domain;

public enum OrderStatus {
    CREATED,
    VALIDATED,
    PLACED,
    PARTIALLY_FILLED,
    EXECUTED,
    REJECTED,
    CANCELLED
}
