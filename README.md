# Bank | Branch operations sandbox

A local evaluation tool for training and QA teams. Use fictional data only. No payment rails are connected.

## Run a demonstration

1. Extract the ZIP on Windows with JDK 17 and MySQL Server 8.0. Set MYSQL_HOME if installed elsewhere. The first source build needs Maven Central access. The presenter kit includes the executable JAR.
2. Run **Start-Demo.cmd**. When prompted, choose two different temporary passwords for operator and auditor. Use 12–64 characters. Input is hidden. Keep the console open. Initial database setup can take a minute.
3. The browser opens after startup. If needed, enter `http://127.0.0.1:8081/` on this computer after the Started message. This address works only while the server is running. Check GET /health for availability.
4. Sign in as operator. Transfer INR 250 from DEMO-1000 to DEMO-1001. Find the receipt reference in Statements and select Reconcile ledger. Sign out and sign in as auditor to review the two entries with read-only access.
5. Press Ctrl+C to stop. The .showcase database persists. A fresh demo has four fictional profiles, seven entries and INR 245,500 total. The first two balances start at INR 23,500 and INR 51,500. Sample records load only when the showcase customer table is empty.

## Operating model

Start-Bank.cmd runs a separate, initially empty .bank-demo database. Both local modes use the installed MySQL binaries with a private data directory. Never commit these directories or credentials. Set BANK_OPERATOR_PASSWORD and BANK_AUDITOR_PASSWORD in a private environment for non-interactive launches. These local accounts are recreated at startup. Override BANK_DB_URL, BANK_DB_USER and BANK_DB_PASSWORD only for a new disposable schema outside showcase mode. Hibernate updates it automatically. Rebuild after edits with `mvnw.cmd -DskipTests package`.

Spring Security checks roles and CSRF tokens. GET /session supplies csrf. POST /login uses form fields username, password and _csrf. Refresh /session after login, retain the cookie and send X-CSRF-TOKEN on writes. POST /logout ends the session. Operators can post and manage records. Auditors can review and export.

Each new deposit, withdrawal or transfer requires a UUID in Idempotency-Key. Retry the same instruction with the same key to receive the original result. Changed details return 409. The MySQL reservation, account changes and ledger entries commit together. Failed instructions roll back the reservation. GET /reconciliation checks balances against signed sums and checks transfer pairs in a consistent snapshot.

## Workspace

The overview shows the combined balance, customer and account counts, and seven or thirty days of deposits and withdrawals. Internal transfers are excluded from cash flow. Select a day for its statement. A visible tab checks for changes every five seconds, except while a dialog is open.

Use Accounts to view statements, and Customers to add profiles or open accounts. Confirm the amount and account before posting a transaction. Each recorded entry has a printable receipt. Filter statements by customer or reference, date range, transaction type and account. CSV export includes every matching row. Dark mode is stored on this device.

## Walkthrough

1. Add a customer with fictional details. Open two accounts using distinct numbers.
2. Deposit ₹1,000 in the first account. Transfer ₹250 to the second, then withdraw ₹50 from the second. Expected balances are ₹750 and ₹200.
3. Open Statement for either account. The transfer legs share a reference. Each row shows the balance after that entry.
4. Attempt a ₹900 withdrawal from the first account. The request fails and the balance stays at ₹750.

## REST endpoints

- GET /customers and GET /account list records. POST creates, PUT /{id} edits and DELETE /{id} removes an unused record. Customers use name, email and phone. Accounts use customerId, accountNumber and accountType. Account IDs in URLs are internal numeric IDs.
- POST /account/{id}/deposit or /withdraw accepts `{"amount": 100.50}`. POST /account/{id}/transfer accepts `{"toAccountId": 2, "amount": 25.50}`.
- GET /account/{id}/transactions gives a statement. GET /transactions and /transactions/{id} return history and single entries. The old /transaction alias also works.
- Invalid input returns 400, missing records 404 and protected records or duplicate numbers 409. Transactions use decimal arithmetic, row locks and a single Spring transaction per operation.

## Verification

Run `mvnw.cmd test` for unit tests. For HTTP checks, set both test passwords in two shells and leave BANK_DB_URL unset. Launch `java -Dbank.test=true -Dserver.port=18191 -jar target/Bank-Management-System-0.0.1-SNAPSHOT.jar`. In the other shell run `node check.mjs` with Node 20 or later. This writes synthetic data in target/check-db. The checks cover authentication, authorization, duplicate retries, decimal arithmetic, concurrency and rollback.

## Limits

For supervised training and QA only. Before larger trials add pagination, named identities, rate limits, migrations, approvals, independent audit retention and tested recovery. Require independent security, operational and compliance reviews before any use with real funds or customer records.
