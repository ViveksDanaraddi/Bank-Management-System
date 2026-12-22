package com.aizen.Bank_Management_Practice.controller;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;

@RestController
public class ReconciliationController {
    private final JdbcTemplate db;
    public ReconciliationController(JdbcTemplate db) { this.db = db; }

    public record Report(Instant checkedAt, long accounts, long entries, long balanceErrors, long pairErrors) {}

    @GetMapping("/reconciliation")
    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public Report check() {
        long balances = count("""
            SELECT COUNT(*) FROM account a LEFT JOIN (
                SELECT account_id, SUM(CASE WHEN transaction_type IN ('DEPOSIT','TRANSFER_IN')
                   THEN amount ELSE -amount END) AS net
                FROM bank_transaction GROUP BY account_id
            ) x ON a.id=x.account_id WHERE a.balance<>COALESCE(x.net,0)
            """);
        long pairs = count("""
            SELECT COUNT(*) FROM (
                SELECT reference FROM bank_transaction
                WHERE transaction_type IN ('TRANSFER_OUT','TRANSFER_IN')
                GROUP BY reference HAVING COUNT(*)<>2 OR COUNT(DISTINCT transaction_type)<>2
                    OR COUNT(DISTINCT account_id)<>2 OR MIN(amount)<>MAX(amount)
                    OR COUNT(counterparty_id)<>2 OR MIN(account_id)<>MIN(counterparty_id)
                    OR MAX(account_id)<>MAX(counterparty_id) OR SUM(account_id=counterparty_id)>0
            ) bad_pairs
            """);
        return new Report(Instant.now(),count("SELECT COUNT(*) FROM account"),
            count("SELECT COUNT(*) FROM bank_transaction"), balances, pairs);
    }

    private long count(String sql) { return db.queryForObject(sql,Long.class); }
}
