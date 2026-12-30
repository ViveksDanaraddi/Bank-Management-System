# Bank Management System

A branch operations simulator built with Java 17, Spring Boot, Spring Security and MySQL. An operator can open accounts, post deposits and withdrawals, and transfer money between two accounts. An auditor can review statements, export records and reconcile balances. All amounts are in INR. The application uses fictional data and has no connection to payment networks.

[Two-minute demo](docs/Bank-Demo.mp4) · [Postman collection](postman/Bank.postman_collection.json) · [Debugging a fractional recipient ID](docs/fractional-id.md) · [Interview walkthrough](docs/walkthrough.md) · [Test runs](https://github.com/ViveksDanaraddi/Bank-Management-System/actions/workflows/bank-tests.yml)

## Follow one transaction

[Preview eight frames](docs/Preview.jpg) or download the [captioned MP4](docs/Bank-Demo.mp4?raw=1). It shows a live browser session against a disposable MySQL instance. At 00:29 the transfer posts, at 01:16 the server refuses the withdrawal and at 01:41 the ledger is reconciled. The API overlay displays the response returned by Spring. [Recording script](https://github.com/ViveksDanaraddi/Bank-Management-System/blob/e2ecfa474711689d5a34e9d444e2f3a3a43b257a/demo/record.mjs) · [Recording run](https://github.com/ViveksDanaraddi/Bank-Management-System/actions/runs/52723388191)

Asha starts with INR 1,000 and Dev with INR 0. A transfer of INR 250 creates two entries with the same reference. Asha then tries to withdraw INR 900.

| Step | Asha | Dev | Total ledger entries | Result |
| --- | ---: | ---: | ---: | --- |
| Opening deposit | 1,000 | 0 | 1 | Deposit recorded |
| Transfer of 250 | 750 | 250 | 3 | Debit and credit recorded together |
| Withdrawal of 900 | 750 | 250 | 3 | HTTP 400 for insufficient funds |
| Reconciliation | 750 | 250 | 3 | No balance errors or unpaired transfers |

The form catches the overdraft locally. A direct API request checks that the server also rejects it. Read the balances and transactions again to verify that nothing changed. The [MySQL test](src/test/java/com/aizen/Bank_Management_Practice/PostingMySqlIT.java) covers a different case where the credit fails after the sender's balance has already changed in memory.

## Architecture

```mermaid
flowchart TD
    A["Browser or Postman"] --> B["Spring Security, session and CSRF checks"]
    B --> C["REST controllers and request validation"]
    C --> D["CustomerService and AccountService"]
    C --> E["PostingService"]
    E --> F["TransactionService"]
    D --> G["Spring Data JPA"]
    F --> G
    G --> H[("MySQL")]
    E --> I["JdbcTemplate"]
    C --> J["ReconciliationController"]
    J --> I
    I --> H
```

1. [TransactionController](src/main/java/com/aizen/Bank_Management_Practice/controller/TransactionController.java) reads the authenticated operator, account ID, request key and validated amount.
2. [PostingService](src/main/java/com/aizen/Bank_Management_Practice/service/PostingService.java) reserves the UUID in MySQL. A matching retry returns the previous receipt. Changing the instruction under an existing key returns HTTP 409.
3. [TransactionService](src/main/java/com/aizen/Bank_Management_Practice/service/TransactionService.java) uses `BigDecimal` and locks both account rows in ascending ID order. This keeps opposite transfers from taking those two locks in conflicting order.
4. The reservation, balance changes and ledger entries share a Spring transaction. If a runtime exception escapes, Spring rolls them back together.
5. [ReconciliationController](src/main/java/com/aizen/Bank_Management_Practice/controller/ReconciliationController.java) compares each balance with the signed sum of its entries and checks the two sides of each transfer in one repeatable-read snapshot.

## Database relationships

```mermaid
erDiagram
    customer ||--o{ account : owns
    account ||--o{ bank_transaction : records
    posting_request |o..|{ bank_transaction : "receipt matches reference"
    customer {
        bigint id PK
        string name
        string email
        string phone
    }
    account {
        bigint id PK
        bigint customer_id FK
        string account_number UK
        string account_type
        decimal balance
    }
    bank_transaction {
        bigint id PK
        bigint account_id FK
        string transaction_type
        decimal amount
        decimal balance_after
        string reference
        bigint counterparty_id
        timestamp created_at
    }
    posting_request {
        string request_id PK
        string instruction
        string receipt
        timestamp recorded_at
    }
```

Balances and amounts use `DECIMAL(15,2)`. The two solid relationships are foreign keys. The dotted relationship is a lookup by reference. One successful request points to one entry for a deposit or withdrawal and two for a transfer. The optional counterparty ID records the other account. An account with history cannot be deleted or renumbered.

## Run locally

Install JDK 17 and MySQL Server 8.0. The Maven wrapper needs network access on the first build. Clone the project with an account that can read this repository.

```sh
git clone https://github.com/ViveksDanaraddi/Bank-Management-System.git
cd Bank-Management-System
# While the pull request is open, select the branch with the tests.
git switch bank-transaction-proof
```

### Windows with an isolated database

Run `Start-Demo.cmd` and choose two different temporary passwords, one each for `operator` and `auditor`. Each must contain 12–64 characters and fit within 72 UTF-8 bytes. The dashboard opens at [127.0.0.1:8081](http://127.0.0.1:8081/). Check [health](http://127.0.0.1:8081/health) if startup takes a while.

- If MySQL is outside its default installation directory, set `MYSQL_HOME` to the directory containing `bin`.
- The first launch seeds four fictional profiles and seven ledger entries in `.showcase`. For an empty database, launch `Start-Bank.cmd` with `BANK_DB_URL` unset. It uses `.bank-demo` instead.
- These folders persist between runs. Keep the console open and use Ctrl+C to stop. After code changes rebuild with `.\mvnw.cmd package` before using the launchers again.

### Any OS with a separate MySQL schema

Create an empty local schema named `bank_demo` and give a dedicated user access to that schema only. Hibernate updates its tables on startup. Set the following in a private shell. The example uses Bash and prompts for the passwords without echoing them.

```bash
export BANK_DB_URL='jdbc:mysql://127.0.0.1:3306/bank_demo'
export BANK_DB_USER='bank_demo'
read -rsp 'MySQL user password: ' BANK_DB_PASSWORD && echo
read -rsp 'Temporary operator password: ' BANK_OPERATOR_PASSWORD && echo
read -rsp 'Temporary auditor password: ' BANK_AUDITOR_PASSWORD && echo
export BANK_DB_PASSWORD BANK_OPERATOR_PASSWORD BANK_AUDITOR_PASSWORD
sh mvnw package
java -jar target/Bank-Management-System-0.0.1-SNAPSHOT.jar
```

The server binds to loopback. Set `BANK_PORT` to override 8081. Use only disposable schemas and never commit credentials or database directories.

## HTTP API

Keep the session cookie across requests. Fetch `GET /session`, then send `POST /login` as a URL-encoded form with `username`, `password` and `_csrf` from the response. Refresh `GET /session` after login. Send the new token in `X-CSRF-TOKEN` on writes, including `POST /logout`. Only operators may change records.

| Method | Path | Input or response |
| --- | --- | --- |
| GET | `/health`, `/session` | Database availability or current user and CSRF token |
| GET, POST | `/customers` | List or create using `name`, `email`, `phone` |
| GET, PUT, DELETE | `/customers/{id}` | Read, edit or delete a customer with no accounts |
| GET, POST | `/account` | List or create using `customerId`, `accountNumber`, `accountType` |
| GET, PUT, DELETE | `/account/{id}` | Read, edit details or delete an unused account |
| POST | `/account/{id}/deposit`, `/account/{id}/withdraw` | `{"amount":100.50}` returns one receipt |
| POST | `/account/{id}/transfer` | `{"toAccountId":2,"amount":25.50}` returns debit and credit |
| GET | `/account/{id}/transactions` | Account statement, newest first |
| GET | `/transactions`, `/transactions/{id}` | All entries or one entry. The singular alias also works |
| GET | `/reconciliation` | Account count, entry count, balance errors and transfer pair errors |

Use the internal numeric ID in paths and whole numbers for JSON IDs. Each new monetary instruction needs a fresh UUID in `Idempotency-Key`. Repeat the same key only when retrying that instruction. Amounts must be positive with at most two decimal places.

| Response | Meaning |
| --- | --- |
| 400 | Invalid input, insufficient funds or balance limit exceeded |
| 401 | No authenticated session for a protected API |
| 403 | Insufficient privileges or invalid CSRF token |
| 404 | Record not found |
| 409 | Conflicting key, duplicate account number or protected record |

## Verification

[View a passing run with the JUnit, HTTP and Postman results](https://github.com/ViveksDanaraddi/Bank-Management-System/actions/runs/52721926594)

| Check | What it verifies |
| --- | --- |
| [8 unit tests](src/test/java/com/aizen/Bank_Management_Practice/) | Precision, withdrawals down to zero, overdrafts, invalid input, missing recipients and transfer lock order |
| [4 integration tests](src/test/java/com/aizen/Bank_Management_Practice/PostingMySqlIT.java) | Spring JSON parsing, committed MySQL state, rollback and conflicting request keys |
| [51 HTTP checks](check.mjs) | Real login, permissions, validation, concurrent requests, duplicate retries and reconciliation |
| [Postman collection](postman/Bank.postman_collection.json) | 20 requests and 38 assertions from login to sign-out |

Run `sh mvnw test` on Unix or `.\mvnw.cmd test` on Windows for the unit tests. For the integration tests, set both temporary staff passwords in the environment. On Windows leave `BANK_DB_URL` unset to use the isolated `target/check-db` instance. Otherwise use a disposable local `bank_test` schema and set `BANK_DB_URL=jdbc:mysql://127.0.0.1:3306/bank_test` plus credentials for that schema.

```bash
sh mvnw -Dtest='*Test,*Tests,PostingMySqlIT' package
java -Dserver.port=18191 -Dbank.test=true -jar target/Bank-Management-System-0.0.1-SNAPSHOT.jar
```

When the application is ready, run `node check.mjs` from a second shell with the same staff passwords and Node 22. The script writes fictional records. The [CI workflow](.github/workflows/bank-tests.yml) also runs the collection with Newman against a disposable MySQL service.

### Run in Postman

1. Import the [collection](postman/Bank.postman_collection.json). Start with an empty cookie jar and enable cookies.
2. Create a local environment value named `operatorPassword`. Keep it private. The default `baseUrl` is `http://127.0.0.1:8081`. Override it if necessary.
3. Run all requests **in order in Collection Runner**. The requests share temporary variables for IDs, keys and CSRF tokens. Each run adds one fictional customer, two accounts and four ledger entries.
4. Expect INR 750 and INR 200 after a deposit of 1,000, a transfer of 250 and a withdrawal of 50. Replaying the transfer and rejecting an overdraft must leave no extra entries.

## Scope

This is a local training application. It uses two in-memory staff identities and Hibernate schema updates. A production deployment would need named identities, independent audit retention, migration and recovery procedures, operational controls and security review.
