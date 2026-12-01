package com.example.wallet.api.request;

import com.fasterxml.jackson.databind.JsonNode;

public record DepositRequest(long amountPaise) {
    public static DepositRequest fromJson(JsonNode body) {
        return new DepositRequest(WalletRequestBody.readAmountPaise(body));
    }
}
