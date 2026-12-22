package com.aizen.Bank_Management_Practice.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.aizen.Bank_Management_Practice.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByAccountIdOrderByIdDesc(Long accountId);
    List<Transaction> findByReferenceOrderByIdAsc(String reference);
    boolean existsByAccountId(Long accountId);
}
