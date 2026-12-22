package com.aizen.Bank_Management_Practice.service;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.aizen.Bank_Management_Practice.DTO.AccountRequest;
import com.aizen.Bank_Management_Practice.DTO.AccountResponse;
import com.aizen.Bank_Management_Practice.entity.Account;
import com.aizen.Bank_Management_Practice.entity.Customer;
import com.aizen.Bank_Management_Practice.exception.*;
import com.aizen.Bank_Management_Practice.repository.*;

@Service
@Transactional(readOnly = true)
public class AccountService {
    private final AccountRepository accounts;
    private final CustomerRepository customers;
    private final TransactionRepository transactions;

    public AccountService(AccountRepository accounts, CustomerRepository customers, TransactionRepository transactions) {
        this.accounts = accounts;
        this.customers = customers;
        this.transactions = transactions;
    }

    @Transactional
    public AccountResponse createAccount(AccountRequest request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new CustomerNotFoundException("Choose an existing customer."));
        Account account = new Account();
        account.setCustomer(customer);
        applyDetails(account, request, 0L);
        return AccountResponse.from(accounts.save(account));
    }

    public List<AccountResponse> getAllAccount() {
        return accounts.findAll().stream().map(AccountResponse::from).toList();
    }

    public AccountResponse getAccountById(Long id) {
        return accounts.findById(id).map(AccountResponse::from).orElseThrow(() -> missing(id));
    }

    @Transactional
    public AccountResponse updateAccount(Long id, AccountRequest request) {
        Account account = accounts.lockById(id).orElseThrow(() -> missing(id));
        if (!account.getCustomer().getId().equals(request.customerId())) {
            throw new ConflictException("Account ownership cannot be changed.");
        }
        if (!account.getAccountNumber().equalsIgnoreCase(request.accountNumber()) && transactions.existsByAccountId(id)) {
            throw new ConflictException("An account with transaction history cannot be renumbered.");
        }
        applyDetails(account, request, id);
        return AccountResponse.from(account);
    }

    private void applyDetails(Account account, AccountRequest request, Long excludeId) {
        String number = request.accountNumber().toUpperCase(Locale.ROOT);
        if (accounts.existsByAccountNumberIgnoreCaseAndIdNot(number, excludeId)) {
            throw new DuplicateAccountNumberException("This account number is already in use.");
        }
        account.setAccountNumber(number);
        account.setAccountType(request.accountType().strip());
    }

    @Transactional
    public void deleteAccount(Long id) {
        Account account = accounts.lockById(id).orElseThrow(() -> missing(id));
        if (account.getBalance().signum() != 0 || transactions.existsByAccountId(id)) {
            throw new ConflictException("Only unused accounts with a zero balance can be deleted.");
        }
        accounts.delete(account);
    }

    private AccountNotFoundException missing(Long id) {
        return new AccountNotFoundException("Account " + id + " was not found.");
    }
}
