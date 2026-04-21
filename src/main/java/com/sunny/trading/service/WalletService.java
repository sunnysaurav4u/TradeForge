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
import java.util.UUID;

@Service
public class WalletService {
    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final UserAccountService userAccountService;

    public WalletService(WalletRepository walletRepository, LedgerEntryRepository ledgerEntryRepository, UserAccountService userAccountService) {
        this.walletRepository = walletRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.userAccountService = userAccountService;
    }

    @Transactional
    public Wallet deposit(DepositFundsRequest request) {
        userAccountService.get(request.userId());
        Wallet wallet = walletRepository.findById(request.userId())
                .orElseGet(() -> new Wallet(request.userId(), BigDecimal.ZERO));
        wallet.credit(request.amount());
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(request.userId(), LedgerEntryType.CASH_DEPOSIT, request.amount(), savedWallet.getAvailableCash(), null);
        return savedWallet;
    }

    @Transactional
    public Wallet withdraw(WithdrawFundsRequest request) {
        userAccountService.get(request.userId());
        Wallet wallet = get(request.userId());
        wallet.debit(request.amount());
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(request.userId(), LedgerEntryType.CASH_WITHDRAWAL, request.amount().negate(), savedWallet.getAvailableCash(), null);
        return savedWallet;
    }

    @Transactional
    public void debitForBuyOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.debit(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.ORDER_BUY_DEBIT, amount.negate(), savedWallet.getAvailableCash(), orderId);
    }

    @Transactional
    public void creditForSellOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = walletRepository.findById(userId)
                .orElseGet(() -> new Wallet(userId, BigDecimal.ZERO));
        wallet.credit(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.ORDER_SELL_CREDIT, amount, savedWallet.getAvailableCash(), orderId);
    }

    @Transactional
    public void holdCashForOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.hold(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.CASH_HOLD, amount.negate(), savedWallet.getAvailableCash(), orderId);
    }

    @Transactional
    public void releaseHeldCashForOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.release(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.CASH_RELEASE, amount, savedWallet.getAvailableCash(), orderId);
    }

    @Transactional
    public void consumeHeldCashForOrder(String userId, BigDecimal amount, UUID orderId) {
        Wallet wallet = get(userId);
        wallet.consumeHeld(amount);
        Wallet savedWallet = walletRepository.save(wallet);
        recordLedgerEntry(userId, LedgerEntryType.HELD_CASH_CONSUMED, amount.negate(), savedWallet.getAvailableCash(), orderId);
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
}
