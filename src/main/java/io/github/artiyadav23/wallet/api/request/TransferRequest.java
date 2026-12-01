package io.github.artiyadav23.wallet.api.request;

import com.fasterxml.jackson.databind.JsonNode;

public record TransferRequest(String fromAccountId, String toAccountId, long amountPaise) {
    public static TransferRequest fromJson(JsonNode body) {
        long amountPaise = WalletRequestBody.readAmountPaise(body);
        return new TransferRequest(body.path("fromAccountId").textValue(),
                body.path("toAccountId").textValue(), amountPaise);
    }
}
