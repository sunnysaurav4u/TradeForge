package com.sunny.trading.service;

import com.sunny.trading.api.request.DepositFundsRequest;
import com.sunny.trading.api.request.WithdrawFundsRequest;
import com.sunny.trading.domain.LedgerEntry;
import com.sunny.trading.domain.LedgerEntryType;
import com.sunny.trading.domain.Wallet;
import com.sunny.trading.repository.LedgerEntryRepository;
import com.sunny.trading.repository.WalletRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class WalletService {
    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final UserAccountService userAccountService;
    private final OutboxService outboxService;

    public WalletService(
            WalletRepository walletRepository,
            LedgerEntryRepository ledgerEntryRepository,
            UserAccountService userAccountService,
            OutboxService outboxService
    ) {
        this.walletRepository = walletRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.userAccountService = userAccountService;
        this.outboxService = outboxService;
    }

    @Transactional
    public Wallet deposit(DepositFundsRequest request) {
        userAccountService.get(request.userId());
        Wallet wallet = walletRepository.findById(request.userId())
                .orElseGet(() -> new Wallet(request.userId(), BigDecimal.ZERO));
        wallet.credit(request.amount());
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(request.userId(), LedgerEntryType.CASH_DEPOSIT, request.amount(), savedWallet.getAvailableCash(), null);
        recordOutboxEvent("WALLET", request.userId(), "CASH_DEPOSITED", request.amount(), savedWallet, null);
        return savedWallet;
    }

    @Transactional
    public Wallet withdraw(WithdrawFundsRequest request) {
        userAccountService.get(request.userId());
        Wallet wallet = get(request.userId());
        wallet.debit(request.amount());
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(request.userId(), LedgerEntryType.CASH_WITHDRAWAL, request.amount().negate(), savedWallet.getAvailableCash(), null);
        recordOutboxEvent("WALLET", request.userId(), "CASH_WITHDRAWN", request.amount(), savedWallet, null);
        return savedWallet;
    }

    @Transactional
    public void debitForBuyOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.debit(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.ORDER_BUY_DEBIT, amount.negate(), savedWallet.getAvailableCash(), orderId);
        recordOutboxEvent("WALLET", userId, "ORDER_BUY_DEBIT_POSTED", amount, savedWallet, orderId);
    }

    @Transactional
    public void creditForSellOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = walletRepository.findById(userId)
                .orElseGet(() -> new Wallet(userId, BigDecimal.ZERO));
        wallet.credit(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.ORDER_SELL_CREDIT, amount, savedWallet.getAvailableCash(), orderId);
        recordOutboxEvent("WALLET", userId, "ORDER_SELL_CREDIT_POSTED", amount, savedWallet, orderId);
    }

    @Transactional
    public void holdCashForOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.hold(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.CASH_HOLD, amount.negate(), savedWallet.getAvailableCash(), orderId);
        recordOutboxEvent("WALLET", userId, "FUNDS_BLOCKED", amount, savedWallet, orderId);
    }

    @Transactional
    public void releaseHeldCashForOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.release(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.CASH_RELEASE, amount, savedWallet.getAvailableCash(), orderId);
        recordOutboxEvent("WALLET", userId, "FUNDS_RELEASED", amount, savedWallet, orderId);
    }

    @Transactional
    public void consumeHeldCashForOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.consumeHeld(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.HELD_CASH_CONSUMED, amount.negate(), savedWallet.getAvailableCash(), orderId);
        recordOutboxEvent("WALLET", userId, "HELD_FUNDS_CONSUMED", amount, savedWallet, orderId);
    }

    public Wallet get(String userId) {
        return walletRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found for user: " + userId));
    }

    public List<LedgerEntry> listLedger(String userId) {
        return ledgerEntryRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private void recordLedgerEntry(String userId, LedgerEntryType type, BigDecimal amount, BigDecimal balanceAfter, UUID referenceId) {
        ledgerEntryRepository.save(new LedgerEntry(userId, type, amount, balanceAfter, referenceId));
    }

    private void recordOutboxEvent(String aggregateType, String userId, String eventType, BigDecimal amount, Wallet wallet, UUID referenceId) {
        outboxService.record(
                aggregateType,
                userId,
                eventType,
                Map.of(
                        "userId", userId,
                        "amount", amount,
                        "availableCash", wallet.getAvailableCash(),
                        "heldCash", wallet.getHeldCash(),
                        "totalCash", wallet.getTotalCash(),
                        "referenceId", referenceId == null ? "" : referenceId.toString()
                )
        );
    }
}
