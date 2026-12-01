package io.github.artiyadav23.wallet;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import io.github.artiyadav23.wallet.model.Account;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WalletApiTest {
    @Autowired
    private TestRestTemplate http;
    private String from;
    private String to;

    @BeforeEach
    void fundSender() {
        from = createAccount();
        to = createAccount();
        var deposit = http.postForEntity("/accounts/" + from + "/deposits",
                Map.of("amountPaise", 100), Account.class);
        assertThat(deposit.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deposit.getBody()).isEqualTo(new Account(from, 100));
    }

    @Test
    void transfersEntireAvailableBalance() {
        var response = transfer(100);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().at("/from/balancePaise").longValue()).isZero();
        assertThat(response.getBody().at("/to/balancePaise").longValue()).isEqualTo(100);
        assertThat(balance(from)).isZero();
        assertThat(balance(to)).isEqualTo(100);
    }

    @Test
    void rejectsOverdraftWithoutChangingEitherBalance() {
        var response = transfer(101);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().path("error").asText()).isEqualTo("insufficient_funds");
        assertThat(balance(from)).isEqualTo(100);
        assertThat(balance(to)).isZero();
    }

    @Test
    void concurrentTransfersPreserveFunds() throws Exception {
        var first = CompletableFuture.supplyAsync(() -> transfer(60));
        var second = CompletableFuture.supplyAsync(() -> transfer(60));
        CompletableFuture.allOf(first, second).get(10, TimeUnit.SECONDS);

        assertThat(List.of(first.join(), second.join()))
                .extracting(ResponseEntity::getStatusCode)
                .containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
        assertThat(balance(from)).isEqualTo(40);
        assertThat(balance(to)).isEqualTo(60);
    }

    @Test
    void rejectsFractionalPaise() {
        var response = transfer(10.5);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().path("error").asText()).isEqualTo("invalid_amount");
        assertThat(balance(from)).isEqualTo(100);
        assertThat(balance(to)).isZero();
    }

    @Test
    void rejectsDuplicateAmountWithoutChangingBalance() {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var deposit = http.postForEntity("/accounts/" + from + "/deposits",
                new HttpEntity<>("{\"amountPaise\":1,\"amountPaise\":100}", headers), JsonNode.class);

        assertThat(deposit.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(deposit.getBody().path("error").asText()).isEqualTo("invalid_json");
        assertThat(balance(from)).isEqualTo(100);
    }

    @Test
    void rejectsTransferToAccountAtBalanceLimitWithoutDebitingSender() {
        long maxBalance = 9_007_199_254_740_991L;
        var deposit = http.postForEntity("/accounts/" + to + "/deposits",
                Map.of("amountPaise", maxBalance), Account.class);
        assertThat(deposit.getStatusCode()).isEqualTo(HttpStatus.OK);

        var response = transfer(1);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().path("error").asText()).isEqualTo("balance_limit_exceeded");
        assertThat(balance(from)).isEqualTo(100);
        assertThat(balance(to)).isEqualTo(maxBalance);
    }

    @Test
    void returnsNotFoundForUnknownAccount() {
        var response = http.getForEntity("/accounts/missing-account", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().path("error").asText()).isEqualTo("account_not_found");
    }

    @Test
    void rejectsNonObjectDepositBody() {
        var response = http.postForEntity("/accounts/" + from + "/deposits",
                List.of(100), JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().path("error").asText()).isEqualTo("expected_json_object");
        assertThat(balance(from)).isEqualTo(100);
    }

    private String createAccount() {
        var response = http.postForEntity("/accounts", null, Account.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var account = response.getBody();
        assertThat(account.id()).isNotBlank();
        assertThat(account.balancePaise()).isZero();
        return account.id();
    }

    private ResponseEntity<JsonNode> transfer(Number amountPaise) {
        return http.postForEntity("/transfers",
                Map.of("fromAccountId", from, "toAccountId", to, "amountPaise", amountPaise),
                JsonNode.class);
    }

    private long balance(String id) {
        var response = http.getForEntity("/accounts/" + id, Account.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody().balancePaise();
    }
}
