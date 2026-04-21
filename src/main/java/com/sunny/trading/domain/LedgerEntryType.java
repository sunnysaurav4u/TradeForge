package com.sunny.trading.domain;

public enum LedgerEntryType {
    CASH_DEPOSIT,
    CASH_WITHDRAWAL,
    CASH_HOLD,
    CASH_RELEASE,
    HELD_CASH_CONSUMED,
    ORDER_BUY_DEBIT,
    ORDER_SELL_CREDIT
}
