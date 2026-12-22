package com.aizen.Bank_Management_Practice.DTO;

import java.math.BigDecimal;
import java.time.Instant;
import com.aizen.Bank_Management_Practice.entity.Transaction;

public record TransactionResponse(Long id, Long accountId, String transactionType, BigDecimal amount,
                                  BigDecimal balanceAfter, Instant createdAt, String reference, Long counterpartyId) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(t.getId(), t.getAccount().getId(), t.getTransactionType(),
                t.getAmount(), t.getBalanceAfter(), t.getCreatedAt(), t.getReference(), t.getCounterpartyId());
    }
}
