package com.safeai.wallet.model;

public record TransferResult(Account from, Account to, long amountPaise) {}
