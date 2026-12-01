package io.github.artiyadav23.wallet.exception;

import io.github.artiyadav23.wallet.api.WalletController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = WalletController.class)
public class WalletExceptionHandler {
    @ExceptionHandler(WalletException.class)
    ResponseEntity<ErrorResponse> handleWalletException(WalletException exception) {
        return respond(exception.error());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> handleUnreadableBody() {
        return respond(WalletError.INVALID_JSON);
    }

    private ResponseEntity<ErrorResponse> respond(WalletError error) {
        HttpStatus status = switch (error) {
            case ACCOUNT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INSUFFICIENT_FUNDS, BALANCE_LIMIT_EXCEEDED -> HttpStatus.CONFLICT;
            case INVALID_AMOUNT, INVALID_TRANSFER_ACCOUNTS, EXPECTED_JSON_OBJECT, INVALID_JSON ->
                    HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(error.code()));
    }

    record ErrorResponse(String error) {}
}
