package com.example.wallet.api;

import java.net.URI;

import com.example.wallet.api.request.DepositRequest;
import com.example.wallet.api.request.TransferRequest;
import com.example.wallet.model.Account;
import com.example.wallet.model.TransferResult;
import com.example.wallet.service.WalletService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WalletController {
    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping("/accounts")
    public ResponseEntity<Account> createAccount() {
        Account account = walletService.createAccount();
        return ResponseEntity.created(URI.create("/accounts/" + account.id())).body(account);
    }

    @GetMapping("/accounts/{id}")
    public Account getAccount(@PathVariable String id) {
        return walletService.getAccount(id);
    }

    @PostMapping("/accounts/{id}/deposits")
    public Account deposit(@PathVariable String id, @RequestBody JsonNode body) {
        var request = DepositRequest.fromJson(body);
        return walletService.deposit(id, request.amountPaise());
    }

    @PostMapping("/transfers")
    public TransferResult transfer(@RequestBody JsonNode body) {
        var request = TransferRequest.fromJson(body);
        return walletService.transfer(request.fromAccountId(), request.toAccountId(), request.amountPaise());
    }
}
