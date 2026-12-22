package com.aizen.Bank_Management_Practice.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.aizen.Bank_Management_Practice.DTO.TransactionResponse;
import com.aizen.Bank_Management_Practice.exception.*;
import com.aizen.Bank_Management_Practice.repository.TransactionRepository;

@Service
public class PostingService {
    private final JdbcTemplate db;
    private final TransactionService ledger;
    private final TransactionRepository history;

    public PostingService(JdbcTemplate db, TransactionService ledger, TransactionRepository history) {
        this.db = db;
        this.ledger = ledger;
        this.history = history;
    }

    @Transactional
    public List<TransactionResponse> post(String key, String operator, String kind, Long from, Long to, BigDecimal amount) {
        if (key == null || !key.matches("[a-fA-F0-9]{8}(-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}"))
            throw new InvalidAmountException("Provide a UUID in Idempotency-Key.");
        String id = UUID.fromString(key).toString();
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 ||
            amount.compareTo(new BigDecimal("9999999999999.99")) > 0)
            throw new InvalidAmountException("Provide a positive amount with up to two decimal places.");
        String instruction = operator + "|" + kind + "|" + from + "|" + to + "|" + amount.setScale(2);
        // The unique key serializes concurrent retries. A rollback also releases the reservation.
        db.update("INSERT INTO posting_request(request_id,instruction,recorded_at) VALUES(?,?,UTC_TIMESTAMP(6)) " +
                  "ON DUPLICATE KEY UPDATE request_id=request_id", id, instruction);
        var row = db.queryForMap("SELECT instruction,receipt FROM posting_request WHERE request_id=? FOR UPDATE",id);
        if (!instruction.equals(row.get("instruction")))
            throw new ConflictException("This request ID has already been used with different details.");
        String receipt = (String) row.get("receipt");
        if (receipt != null) {
            return history.findByReferenceOrderByIdAsc(receipt).stream().map(TransactionResponse::from).toList();
        }
        var entries = switch (kind) {
            case "deposit" -> List.of(ledger.deposit(from,amount));
            case "withdraw" -> List.of(ledger.withdraw(from,amount));
            case "transfer" -> ledger.transfer(from,to,amount);
            default -> throw new InvalidAmountException("Unknown operation.");
        };
        db.update("UPDATE posting_request SET receipt=? WHERE request_id=?",entries.get(0).reference(),id);
        return entries;
    }
}
