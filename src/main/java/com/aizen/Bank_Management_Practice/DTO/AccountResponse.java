package com.aizen.Bank_Management_Practice.DTO;

import java.math.BigDecimal;
import com.aizen.Bank_Management_Practice.entity.Account;

public record AccountResponse(Long id, String accountNumber, String accountType,
                              Long customerId, BigDecimal balance) {
    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getAccountNumber(), account.getAccountType(),
                account.getCustomer().getId(), account.getBalance());
    }
}
