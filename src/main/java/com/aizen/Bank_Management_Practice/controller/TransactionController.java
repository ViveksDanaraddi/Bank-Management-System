package com.aizen.Bank_Management_Practice.controller;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.aizen.Bank_Management_Practice.DTO.*;
import com.aizen.Bank_Management_Practice.service.TransactionService;

@RestController
public class TransactionController {
    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @GetMapping({"/transaction", "/transactions"})
    public List<TransactionResponse> getAllTransaction() {
        return service.getTransaction();
    }

    @GetMapping({"/transaction/{id}", "/transactions/{id}"})
    public TransactionResponse getTransactionById(@PathVariable Long id) {
        return service.getTransactionById(id);
    }

    @GetMapping("/account/{id}/transactions")
    public List<TransactionResponse> statement(@PathVariable Long id) {
        return service.statement(id);
    }

    @PostMapping("/account/{id}/deposit")
    public TransactionResponse deposit(@PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return service.deposit(id, request.amount());
    }

    @PostMapping("/account/{id}/withdraw")
    public TransactionResponse withdraw(@PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return service.withdraw(id, request.amount());
    }

    @PostMapping("/account/{id}/transfer")
    public List<TransactionResponse> transfer(@PathVariable Long id, @Valid @RequestBody TransferRequest request) {
        return service.transfer(id, request.toAccountId(), request.amount());
    }
}
