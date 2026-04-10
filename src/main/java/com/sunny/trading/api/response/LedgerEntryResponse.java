package com.sunny.trading.api.response;

import com.sunny.trading.domain.LedgerEntry;
import com.sunny.trading.domain.LedgerEntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID ledgerEntryId,
        String userId,
        LedgerEntryType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        UUID referenceId,
        Instant createdAt
) {
    public static LedgerEntryResponse from(LedgerEntry ledgerEntry) {
        return new LedgerEntryResponse(
                ledgerEntry.getLedgerEntryId(),
                ledgerEntry.getUserId(),
                ledgerEntry.getType(),
                ledgerEntry.getAmount(),
                ledgerEntry.getBalanceAfter(),
                ledgerEntry.getReferenceId(),
                ledgerEntry.getCreatedAt()
        );
    }
}
