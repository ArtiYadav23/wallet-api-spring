# Wallet API

A Java and Spring Boot HTTP service for creating accounts, depositing funds, transferring funds, and reading balances in integer paise.

## Run locally

1. Install a JDK (17 or later) and [Apache Maven](https://maven.apache.org/install.html) (3.6.3 or later). Open a new terminal and check that `java -version` and `mvn -version` report those versions.
2. Open a terminal in the project directory containing `pom.xml` and run the integration tests.

   ```text
   mvn clean test
   ```

3. Start the API and leave this terminal open.

   ```text
   mvn spring-boot:run
   ```

The API listens at `http://127.0.0.1:3000`. If the port is busy, set `$env:PORT = '3001'` in PowerShell before starting and use that port in the requests below. Press Ctrl+C to stop the service.

To build and run the executable JAR instead, run `mvn package` followed by `java -jar target/wallet-api-1.0.0.jar`.

## Project structure

```text
src/
  main/
    java/io/github/artiyadav23/wallet/
      WalletApplication.java
      api/
        WalletController.java       HTTP endpoints
        request/                    Request records and strict JSON parsing
      exception/                    Wallet errors and centralized HTTP error handling
      model/                        Immutable account and transfer result records
      service/WalletService.java    Balance rules and synchronized in-memory storage
    resources/application.properties
  test/
    java/io/github/artiyadav23/wallet/WalletApiTest.java
pom.xml                             Maven build and dependencies
```

## Endpoints

Send request bodies as JSON with `Content-Type: application/json`.

| Method and path | Request body | Successful response |
| --- | --- | --- |
| `POST /accounts` | Empty | `201` with an account ID and zero balance |
| `GET /accounts/{id}` | Empty | `200` with the account ID and balance |
| `POST /accounts/{id}/deposits` | `{"amountPaise":100}` | `200` with the updated account |
| `POST /transfers` | `{"fromAccountId":"<sender ID>","toAccountId":"<recipient ID>","amountPaise":40}` | `200` with `from`, `to`, and `amountPaise` |

Each account response contains `id` and `balancePaise`.

Deposit and transfer amounts must be positive JSON integers. Duplicate JSON fields are rejected. Amounts and balances are capped at 9,007,199,254,740,991 paise so JavaScript clients can represent them exactly. Invalid input returns `400`, missing accounts return `404`, and insufficient funds or a balance limit violation return `409`. Wallet errors include an `error` code in the response body.

## Verify over HTTP in PowerShell

With the server running, open a second PowerShell terminal and paste this block.

```powershell
$base = 'http://127.0.0.1:3000'
$sender = Invoke-RestMethod -Method Post -Uri "$base/accounts"
$recipient = Invoke-RestMethod -Method Post -Uri "$base/accounts"

Invoke-RestMethod -Method Post -Uri "$base/accounts/$($sender.id)/deposits" `
    -ContentType 'application/json' -Body '{"amountPaise":100}' | Out-Null

$transfer = @{
    fromAccountId = $sender.id
    toAccountId = $recipient.id
    amountPaise = 40
}
Invoke-RestMethod -Method Post -Uri "$base/transfers" `
    -ContentType 'application/json' -Body ($transfer | ConvertTo-Json)

$transfer.amountPaise = 61
try {
    Invoke-RestMethod -Method Post -Uri "$base/transfers" `
        -ContentType 'application/json' -Body ($transfer | ConvertTo-Json) -ErrorAction Stop
    throw 'Expected the transfer to be refused.'
} catch {
    if ($null -eq $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 409) {
        throw
    }
    'Overdraft refused (HTTP 409).'
}

$senderBalance = (Invoke-RestMethod -Uri "$base/accounts/$($sender.id)").balancePaise
$recipientBalance = (Invoke-RestMethod -Uri "$base/accounts/$($recipient.id)").balancePaise
if ($senderBalance -ne 60 -or $recipientBalance -ne 40) {
    throw "Unexpected balances. Sender=$senderBalance, recipient=$recipientBalance."
}
"Sender: $senderBalance paise. Recipient: $recipientBalance paise."
```

The 40-paise transfer succeeds. The 61-paise transfer returns HTTP `409` with `insufficient_funds`. The final balances are **60 paise** for the sender and **40 paise** for the recipient.

## Storage and concurrency

One lock covers balance reads and writes for this in-memory service. A transfer checks both accounts and the resulting balances before writing either update. A refused transfer leaves both balances unchanged, and a concurrent request cannot observe a partially applied transfer.

Balances reset on restart. Retrying a successful deposit or transfer applies it again.

With more time, I would store accounts in SQLite and commit both balance updates in one transaction so balances survive a restart.
