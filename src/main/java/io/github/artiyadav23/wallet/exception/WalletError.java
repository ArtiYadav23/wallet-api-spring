package io.github.artiyadav23.wallet.exception;

public enum WalletError {
    ACCOUNT_NOT_FOUND("account_not_found"),
    INVALID_TRANSFER_ACCOUNTS("invalid_transfer_accounts"),
    INSUFFICIENT_FUNDS("insufficient_funds"),
    INVALID_AMOUNT("invalid_amount"),
    BALANCE_LIMIT_EXCEEDED("balance_limit_exceeded"),
    EXPECTED_JSON_OBJECT("expected_json_object"),
    INVALID_JSON("invalid_json");

    private final String code;

    WalletError(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
