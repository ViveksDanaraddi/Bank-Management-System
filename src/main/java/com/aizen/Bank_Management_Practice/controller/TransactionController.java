package com.aizen.Bank_Management_Practice.controller;

import java.util.List;
import java.security.Principal;
import com.aizen.Bank_Management_Practice.service.PostingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.aizen.Bank_Management_Practice.DTO.*;
import com.aizen.Bank_Management_Practice.service.TransactionService;

@RestController
public class TransactionController {
    private final TransactionService service;

    private final PostingService posting;

    public TransactionController(TransactionService service, PostingService posting) {
        this.posting = posting;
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
    public TransactionResponse deposit(Principal user, @RequestHeader(value="Idempotency-Key",required=false) String key,
            @PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return posting.post(key, user.getName(), "deposit", id, null, request.amount()).get(0);
    }

    @PostMapping("/account/{id}/withdraw")
    public TransactionResponse withdraw(Principal user, @RequestHeader(value="Idempotency-Key",required=false) String key,
            @PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return posting.post(key, user.getName(), "withdraw", id, null, request.amount()).get(0);
    }

    @PostMapping("/account/{id}/transfer")
    public List<TransactionResponse> transfer(Principal user, @RequestHeader(value="Idempotency-Key",required=false) String key,
            @PathVariable Long id, @Valid @RequestBody TransferRequest request) {
        return posting.post(key, user.getName(), "transfer", id, request.toAccountId(), request.amount());
    }
}
