package io.github.artiyadav23.wallet.api.request;

import io.github.artiyadav23.wallet.exception.WalletError;
import io.github.artiyadav23.wallet.exception.WalletException;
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
