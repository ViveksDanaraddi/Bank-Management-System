# A transfer recipient must be a whole account ID

## What went wrong

For a request like `{"toAccountId":2.9,"amount":25.00}`, the service should reject the destination before looking up any account. The application's JSON mapper accepted the fractional number as a Java `Long`. That could turn a malformed destination into an existing account ID.

The failing test demonstrated incorrect input handling on synthetic data. It did not establish a real payment or a loss of funds.

## How to reproduce it

1. Check out [the failing test commit](https://github.com/ViveksDanaraddi/Bank-Management-System/commit/83a90db42584267e21760a87f7a23091e5591c99) in a separate worktree or clone. Use the isolated MySQL setup in the [current README](../README.md#verification).
2. Run `mvn -Dtest=PostingMySqlIT#rejectsFractionalDestinationInsteadOfTruncatingTheAccountId test`. The test creates two accounts, takes the receiver's actual ID and appends `.9` in the JSON body.
3. The test calls the Spring-configured mapper directly. It expects a parsing exception. The [first CI run](https://github.com/ViveksDanaraddi/Bank-Management-System/actions/runs/52720973310) reported **12 tests, 1 failure**. No exception was thrown.
4. Repeat on [the fix commit](https://github.com/ViveksDanaraddi/Bank-Management-System/commit/48d2b1ce8df5de5b896cf5a90d0268c2f2a1cc6b). The [next CI run](https://github.com/ViveksDanaraddi/Bank-Management-System/actions/runs/52721292093) passed all **12 JUnit tests and 51 HTTP checks**.

## Why validation missed it

[TransferRequest](../src/main/java/com/aizen/Bank_Management_Practice/DTO/TransferRequest.java) declares `@NotNull @Positive Long toAccountId`. Spring first asks Jackson to convert the JSON to that Java type. Bean Validation runs afterward. With floating-point to integer coercion enabled, Jackson can discard the fractional part before the positive-number check sees it. Checking the resulting ID in the service is too late to detect the original fraction.

## What changed

The [application configuration](../src/main/resources/application.properties) now includes

```properties
spring.jackson.deserialization.accept-float-as-int=false
```

The change applies to typed integer fields in JSON request bodies, including customer IDs. Clients should send integer IDs such as `2`, even when the fractional part would be zero. Money amounts remain `BigDecimal` and can contain up to two decimal places.

The existing [exception handler](../src/main/java/com/aizen/Bank_Management_Practice/exception/GlobalExceptionHandler.java) maps unreadable requests to HTTP 400. The [integration test](../src/test/java/com/aizen/Bank_Management_Practice/PostingMySqlIT.java) exercises parsing, and [check.mjs](../check.mjs) sends a fractional recipient over HTTP, checks for 400, reads the empty recipient statement and verifies both balances before a valid transfer.

## Rejection versus rollback

This malformed request fails before any posting starts. A separate MySQL test covers a later failure. It funds the recipient up to the account limit and tries to transfer another INR 0.01. The sender's in-memory debit happens before the credit fails. After Spring rolls back, independent reads verify both balances, both statement lengths and the absence of a request reservation. With room in the recipient account, retrying the same instruction succeeds exactly once.
