package com.aizen.Bank_Management_Practice.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.aizen.Bank_Management_Practice.DTO.TransactionResponse;
import com.aizen.Bank_Management_Practice.entity.Account;
import com.aizen.Bank_Management_Practice.entity.Transaction;
import com.aizen.Bank_Management_Practice.exception.*;
import com.aizen.Bank_Management_Practice.repository.AccountRepository;
import com.aizen.Bank_Management_Practice.repository.TransactionRepository;

@Service
@Transactional(readOnly = true)
public class TransactionService {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999999.99");
    private final TransactionRepository transactions;
    private final AccountRepository accounts;

    public TransactionService(TransactionRepository transactions, AccountRepository accounts) {
        this.transactions = transactions;
        this.accounts = accounts;
    }

    // Both balances and both history entries commit together. Lock the lower ID
    // first in either direction so opposite transfers never wait on each other in a cycle.
    @Transactional
    public List<TransactionResponse> transfer(Long fromId, Long toId, BigDecimal amount) {
        if (fromId.equals(toId)) throw new InvalidAmountException("Choose two different accounts.");
        BigDecimal value = money(amount);
        Account first = lock(Math.min(fromId, toId));
        Account second = lock(Math.max(fromId, toId));
        Account sender = fromId < toId ? first : second;
        Account receiver = fromId < toId ? second : first;
        changeBalance(sender, value.negate());
        changeBalance(receiver, value);

        String reference = UUID.randomUUID().toString();
        Instant now = timestamp();
        return List.of(
            recordEntry(sender, "TRANSFER_OUT", value, reference, toId, now),
            recordEntry(receiver, "TRANSFER_IN", value, reference, fromId, now)
        );
    }

    @Transactional
    public TransactionResponse deposit(Long accountId, BigDecimal amount) {
        BigDecimal value = money(amount);
        Account account = lock(accountId);
        changeBalance(account, value);
        return recordEntry(account, "DEPOSIT", value, UUID.randomUUID().toString(), null, timestamp());
    }

    @Transactional
    public TransactionResponse withdraw(Long accountId, BigDecimal amount) {
        BigDecimal value = money(amount);
        Account account = lock(accountId);
        changeBalance(account, value.negate());
        return recordEntry(account, "WITHDRAW", value, UUID.randomUUID().toString(), null, timestamp());
    }

    public List<TransactionResponse> getTransaction() {
        return transactions.findAll(Sort.by("id").descending()).stream().map(TransactionResponse::from).toList();
    }

    public TransactionResponse getTransactionById(Long id) {
        return transactions.findById(id).map(TransactionResponse::from)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction " + id + " was not found."));
    }

    public List<TransactionResponse> statement(Long accountId) {
        if (!accounts.existsById(accountId)) throw missing(accountId);
        return transactions.findByAccountIdOrderByIdDesc(accountId).stream().map(TransactionResponse::from).toList();
    }

    private Account lock(Long id) {
        return accounts.lockById(id).orElseThrow(() -> missing(id));
    }

    private AccountNotFoundException missing(Long id) {
        return new AccountNotFoundException("Account " + id + " was not found.");
    }

    private static BigDecimal money(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_BALANCE) > 0) {
            throw new InvalidAmountException("Use a positive amount with at most two decimal places.");
        }
        return amount.setScale(2);
    }

    private void changeBalance(Account account, BigDecimal change) {
        BigDecimal next = account.getBalance().add(change);
        if (next.signum() < 0) throw new InsufficientBalanceException("Insufficient funds for this transaction.");
        if (next.compareTo(MAX_BALANCE) > 0) throw new InvalidAmountException("Account balance limit exceeded.");
        account.setBalance(next); // JPA flushes the locked, managed account at commit.
    }

    private Instant timestamp() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    private TransactionResponse recordEntry(Account account, String type, BigDecimal value,
                                            String reference, Long otherId, Instant when) {
        Transaction entry = new Transaction(account, type, value, reference, otherId, when);
        return TransactionResponse.from(transactions.save(entry));
    }
}
