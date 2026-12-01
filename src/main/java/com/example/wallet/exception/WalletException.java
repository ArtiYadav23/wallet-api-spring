package com.example.wallet.exception;

public final class WalletException extends RuntimeException {
    private final WalletError error;

    public WalletException(WalletError error) {
        super(error.code());
        this.error = error;
    }

    public WalletError error() {
        return error;
    }
}
