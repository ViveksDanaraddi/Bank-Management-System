package com.aizen.Bank_Management_Practice.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 32)
    private String accountNumber;
    @Column(nullable = false, length = 32)
    private String accountType;
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance = new BigDecimal("0.00");
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    public Long getId() { return id; }
    public String getAccountNumber() { return accountNumber; }
    public String getAccountType() { return accountType; }
    public BigDecimal getBalance() { return balance; }
    public Customer getCustomer() { return customer; }
    public void setAccountNumber(String number) { this.accountNumber = number; }
    public void setAccountType(String type) { this.accountType = type; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}
