package com.aizen.Bank_Management_Practice;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.aizen.Bank_Management_Practice.DTO.*;
import com.aizen.Bank_Management_Practice.exception.*;
import com.aizen.Bank_Management_Practice.service.*;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

// Deliberately no test-level @Transactional. Each read must see committed state.
// Run explicitly with -Dtest=PostingMySqlIT against a disposable MySQL schema.
@SpringBootTest
class PostingMySqlIT {
    @DynamicPropertySource
    static void privateDatabase(DynamicPropertyRegistry registry) throws Exception {
        String url = System.getenv("BANK_DB_URL");
        if (url != null) {
            if (!url.matches("jdbc:mysql://(localhost|127[.]0[.]0[.]1):[0-9]+/bank_test")) {
                throw new IllegalStateException("Use a disposable local bank_test schema.");
            }
            registry.add("spring.datasource.url", () -> url);
            return;
        }
        System.setProperty("bank.test", "true");
        LocalDatabase.start();
        for (String key : new String[]{"url", "username", "password"}) {
            String property = "spring.datasource." + key;
            String value = System.getProperty(property);
            registry.add(property, () -> value);
        }
    }

    @Autowired private AccountService accounts;
    @Autowired private CustomerService customers;
    @Autowired private PostingService postings;
    @Autowired private TransactionService ledger;
    @Autowired private JdbcTemplate db;
    @Autowired private JsonMapper json;
    private Long a;
    private Long b;

    @BeforeEach
    void openTwoAccounts() {
        String run = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        var owner = customers.createCustomer(new CustomerRequest("Test User", run + "@example.com", "0000000000"));
        a = accounts.createAccount(new AccountRequest(run + "A", "Savings", owner.getId())).id();
        b = accounts.createAccount(new AccountRequest(run + "B", "Savings", owner.getId())).id();
    }

    @Test
    void rejectsFractionalDestinationInsteadOfTruncatingTheAccountId() {
        String body = "{\"toAccountId\":" + b + ".9,\"amount\":25.00}";
        assertThrows(JacksonException.class, () -> json.readValue(body, TransferRequest.class));
    }

    private void deposit(Long id, String amount) {
        postings.post(UUID.randomUUID().toString(), "operator", "deposit", id, null, new BigDecimal(amount));
    }

    private void assertState(Long id, String balance, int rows) {
        assertEquals(new BigDecimal(balance), accounts.getAccountById(id).balance());
        assertEquals(rows, ledger.statement(id).size());
    }

    private void assertKeyUnused(String key) {
        assertEquals(0, db.queryForObject(
                "SELECT COUNT(*) FROM posting_request WHERE request_id=?", Integer.class, key));
    }

    @Test
    void failedCreditRollsBackSenderHistoryAndReservationThenAllowsRetry() {
        deposit(a, "75.00");
        deposit(b, "9999999999999.99");
        String key = UUID.randomUUID().toString();
        var amount = new BigDecimal("0.01");
        // The sender is debited in memory before the receiver's limit is checked.
        var failure = assertThrows(InvalidAmountException.class,
                () -> postings.post(key, "operator", "transfer", a, b, amount));
        assertEquals("Account balance limit exceeded.", failure.getMessage());
        assertState(a, "75.00", 1);
        assertState(b, "9999999999999.99", 1);
        assertKeyUnused(key);

        postings.post(UUID.randomUUID().toString(), "operator", "withdraw", b, null, amount);
        var receipt = postings.post(key, "operator", "transfer", a, b, amount);
        assertEquals(2, receipt.size());
        assertEquals(receipt.get(0).reference(), receipt.get(1).reference());
        assertEquals(receipt, postings.post(key, "operator", "transfer", a, b, amount));
        assertState(a, "74.99", 2);
        assertState(b, "9999999999999.99", 3);
    }

    @Test
    void overdraftLeavesBalanceStatementAndRequestTableIntact() {
        deposit(a, "10.00");
        String key = UUID.randomUUID().toString();
        assertThrows(InsufficientBalanceException.class,
                () -> postings.post(key, "operator", "withdraw", a, null, new BigDecimal("10.01")));
        assertState(a, "10.00", 1);
        assertKeyUnused(key);
    }

    @Test
    void changedAmountCannotReuseASuccessfulKey() {
        String key = UUID.randomUUID().toString();
        postings.post(key, "operator", "deposit", a, null, new BigDecimal("12.34"));
        assertThrows(ConflictException.class,
                () -> postings.post(key, "operator", "deposit", a, null, new BigDecimal("12.35")));
        assertState(a, "12.34", 1);
    }
}
