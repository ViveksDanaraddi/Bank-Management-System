# Bank

This is the completed local practice copy of Bank-Management-Practice. The original Downloads folder and existing MySQL service are independent.

## Run on Windows

Double-click **Start-Bank.cmd** or open BankManagementPracticeApplication.java in Eclipse and choose Run As → Java Application. Wait for the Started message and visit http://127.0.0.1:8081. Stop the command window with Ctrl+C before starting again. Only run one copy per project folder.

Requirements are JDK 17 and MySQL Server 8.0. If MySQL is installed elsewhere, set MYSQL_HOME to its install directory. For a fresh source checkout, use Eclipse → File → Import → Existing Maven Projects. The included Maven wrapper downloads dependencies if missing. To rebuild the executable after changing source, run `mvnw.cmd -DskipTests package`.

The default Windows launcher creates its own MySQL data directory in .bank-demo and uses a random local database port. Records persist there between launches. Keep this directory private and outside source control. Alternatively set BANK_DB_URL, BANK_DB_USER and BANK_DB_PASSWORD to use a **new empty** MySQL schema. Hibernate updates the schema. Do not point it at the original database. BANK_PORT overrides the HTTP port.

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

## Testing

Run `mvnw.cmd test` for the unit tests. With the JAR built, start an isolated test instance in a separate command window using `java -Dbank.test=true -Dserver.port=18191 -jar target/Bank-Management-System-0.0.1-SNAPSHOT.jar` with BANK_DB_URL unset. Run `node check.mjs` with Node 18+ only against this test instance. It writes synthetic data under target/check-db and exercises the API including concurrent deposits and rollback.

Local learning project only. There is no user authentication or production access control. Use fictional data and keep the service on loopback.
