package com.sunny.trading.api;

import com.sunny.trading.api.request.DepositFundsRequest;
import com.sunny.trading.api.request.WithdrawFundsRequest;
import com.sunny.trading.api.response.LedgerEntryResponse;
import com.sunny.trading.api.response.WalletResponse;
import com.sunny.trading.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {
    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping("/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public WalletResponse deposit(@Valid @RequestBody DepositFundsRequest request) {
        return WalletResponse.from(walletService.deposit(request));
    }

    @PostMapping("/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public WalletResponse withdraw(@Valid @RequestBody WithdrawFundsRequest request) {
        return WalletResponse.from(walletService.withdraw(request));
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public WalletResponse get(@PathVariable String userId) {
        return WalletResponse.from(walletService.get(userId));
    }

    @GetMapping("/users/{userId}/ledger")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public List<LedgerEntryResponse> ledger(@PathVariable String userId) {
        return walletService.listLedger(userId).stream()
                .map(LedgerEntryResponse::from)
                .toList();
    }
}
