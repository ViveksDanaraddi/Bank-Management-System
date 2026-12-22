package com.aizen.Bank_Management_Practice;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.aizen.Bank_Management_Practice.service.*;
import com.aizen.Bank_Management_Practice.DTO.*;

@Component
class Showcase implements ApplicationRunner {
    private final CustomerService customers;
    private final AccountService accounts;
    private final PostingService postings;

    Showcase(CustomerService customers, AccountService accounts, PostingService postings) {
        this.customers = customers;
        this.accounts = accounts;
        this.postings = postings;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (!Boolean.getBoolean("bank.showcase") || !customers.getAllCustomers().isEmpty()) return;
        String[] names = {"Asha Rao", "Dev Kumar", "Maya Shah", "Rohan Roy"};
        Long[] ids = new Long[names.length];
        for (int i=0; i<names.length; i++) {
            var person = customers.createCustomer(new CustomerRequest(names[i], "sample"+i+"@example.com", "000000000"+i));
            ids[i] = accounts.createAccount(new AccountRequest("DEMO-100"+i,i%2==0?"Savings":"Current",person.getId())).id();
            postings.post(UUID.randomUUID().toString(),"sample","deposit",ids[i],null,BigDecimal.valueOf(25000L*(i+1)));
        }
        postings.post(UUID.randomUUID().toString(),"sample","withdraw",ids[2],null,new BigDecimal("4500"));
        postings.post(UUID.randomUUID().toString(),"sample","transfer",ids[0],ids[1],new BigDecimal("1500"));
    }
}
