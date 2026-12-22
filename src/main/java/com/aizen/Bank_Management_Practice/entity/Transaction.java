package com.aizen.Bank_Management_Practice.entity;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "bank_transaction", indexes = {@Index(name = "history", columnList = "account_id,id"), @Index(name="receipt_lookup", columnList="reference")})
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, updatable = false)
    private String transactionType;
    @Column(nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal balanceAfter;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", updatable = false)
    private Account account;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false, updatable = false, length = 36)
    private String reference;
    @Column(updatable = false)
    private Long counterpartyId;

    protected Transaction() {}

    public Transaction(Account account, String type, BigDecimal amount, String reference,
                       Long counterpartyId, Instant createdAt) {
        this.account = account;
        this.transactionType = type;
        this.amount = amount;
        this.balanceAfter = account.getBalance();
        this.createdAt = createdAt;
        this.reference = reference;
        this.counterpartyId = counterpartyId;
    }

    public Long getId() { return id; }
    public String getTransactionType() { return transactionType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public Account getAccount() { return account; }
    public Instant getCreatedAt() { return createdAt; }
    public String getReference() { return reference; }
    public Long getCounterpartyId() { return counterpartyId; }
}
