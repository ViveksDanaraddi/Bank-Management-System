# Explaining a transfer in an interview

## A 45-second walkthrough

“This is a Spring Boot banking simulator. Asha has INR 1,000 and sends INR 250 to Dev. I expect two entries with one reference, and balances of INR 750 and INR 250. The app locks both accounts in the same order for every transfer. Spring commits the debit, credit and history together. If the client retries the same request, the bank returns the original receipt. Next, I try to withdraw INR 900 from Asha. The API rejects the request. I read the accounts and statement again to show the balances and history stayed the same.”

## Five places to open in the code

| Open | Point out | Explain |
| --- | --- | --- |
| [TransactionController.transfer](../src/main/java/com/aizen/Bank_Management_Practice/controller/TransactionController.java) | `@Valid`, `Principal`, `Idempotency-Key` | The controller reads the signed-in user, the account and the amount. The key identifies this instruction across retries. |
| [PostingService.post](../src/main/java/com/aizen/Bank_Management_Practice/service/PostingService.java) | `@Transactional`, `INSERT`, `FOR UPDATE` | An instruction gets a unique request row. A retry waits for the first request, then reuses its receipt. Different details with the same key cause a conflict. |
| [TransactionService.transfer](../src/main/java/com/aizen/Bank_Management_Practice/service/TransactionService.java) | `Math.min`, `Math.max`, `changeBalance` | Taking the lower account ID first keeps two opposite transfers from each holding the lock the other needs. The sender is still chosen by the request. |
| [TransactionService.recordEntry](../src/main/java/com/aizen/Bank_Management_Practice/service/TransactionService.java) | Shared reference and timestamp | Each account has its own entry and resulting balance. The reference lets us connect both entries. |
| [PostingMySqlIT](../src/test/java/com/aizen/Bank_Management_Practice/PostingMySqlIT.java) | `failedCreditRollsBackSenderHistoryAndReservationThenAllowsRetry` | A test pushes the receiving account to its limit and sends one more paisa. A new database read proves the sender kept the money. |

## Three questions worth practising

**Why is there no explicit save for the balance?**

JPA tracks changes to an account loaded inside the transaction. At commit, Hibernate writes the new balance to MySQL. The new transaction entry is a different object, so the code saves it explicitly.

**Is a rejected withdrawal proof of rollback?**

An overdraft is caught before the new balance is assigned. To demonstrate rollback, the MySQL test also causes the receiver's limit check to fail after the sender's balance changes. It checks the balances, entry counts and request key after the exception. The test itself has no wrapping transaction, so the reads observe committed data.

**What bug did the tests uncover?**

“The API expected a whole-number destination. A test passed a value ending in .9 and the JSON mapper accepted it. By the time the positive-number validation ran, it had already been converted to an integer. I can show the failing test, the configuration change, and the HTTP check proving that the server now returns 400.”

[Open the debugging notes and both commits](fractional-id.md)

## What to say about scope

The accounts are fictional. This project demonstrates local transaction handling, role-based access and testing. It does not connect to real banking networks. Be specific about which changes you wrote, which were AI-assisted and which you personally ran or reviewed.
