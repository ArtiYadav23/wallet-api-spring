package com.example.wallet.api.request;

import com.example.wallet.exception.WalletError;
import com.example.wallet.exception.WalletException;
import com.fasterxml.jackson.databind.JsonNode;

final class WalletRequestBody {
    private WalletRequestBody() {}

    static long readAmountPaise(JsonNode body) {
        if (!body.isObject()) {
            throw new WalletException(WalletError.EXPECTED_JSON_OBJECT);
        }

        JsonNode amount = body.path("amountPaise");
        if (!amount.isIntegralNumber() || !amount.canConvertToLong()) {
            throw new WalletException(WalletError.INVALID_AMOUNT);
        }
        return amount.longValue();
    }
}
