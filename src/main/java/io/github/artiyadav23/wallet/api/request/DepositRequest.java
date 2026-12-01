package io.github.artiyadav23.wallet.api.request;

import com.fasterxml.jackson.databind.JsonNode;

public record DepositRequest(long amountPaise) {
    public static DepositRequest fromJson(JsonNode body) {
        return new DepositRequest(WalletRequestBody.readAmountPaise(body));
    }
}
