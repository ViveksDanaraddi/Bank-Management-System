package com.aizen.Bank_Management_Practice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;
import com.aizen.Bank_Management_Practice.DTO.TransactionResponse;
import com.aizen.Bank_Management_Practice.entity.*;
import com.aizen.Bank_Management_Practice.exception.*;
import com.aizen.Bank_Management_Practice.repository.*;
import com.aizen.Bank_Management_Practice.service.TransactionService;

class TransactionServiceTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final TransactionRepository history = mock(TransactionRepository.class);
    private final TransactionService service = new TransactionService(history, accounts);

    private Account account(long id, String balance) {
        Account account = new Account();
        ReflectionTestUtils.setField(account, "id", id);
        account.setBalance(new BigDecimal(balance));
        when(accounts.lockById(id)).thenReturn(Optional.of(account));
        return account;
    }

    private void saveEntries() {
        when(history.save(any(Transaction.class))).thenAnswer(call -> call.getArgument(0));
    }

    private void checkReceipt(TransactionResponse entry, String kind, String amount, String balance) {
        assertEquals(kind, entry.transactionType());
        assertEquals(new BigDecimal(amount), entry.amount());
        assertEquals(new BigDecimal(balance), entry.balanceAfter());
        assertNotNull(entry.reference());
    }

    @Test
    void depositPreservesPaiseAndRecordsTheNewBalance() {
        Account a = account(1, "0.10");
        saveEntries();
        var receipt = service.deposit(1L, new BigDecimal("0.2"));
        assertEquals(new BigDecimal("0.30"), a.getBalance());
        assertEquals(1L, receipt.accountId());
        checkReceipt(receipt, "DEPOSIT", "0.20", "0.30");
        verify(history).save(any(Transaction.class));
    }

    @Test
    void withdrawalRecordsPositiveAmountAndReducesBalance() {
        Account a = account(1, "500.00");
        saveEntries();
        var receipt = service.withdraw(1L, new BigDecimal("75.25"));
        assertEquals(new BigDecimal("424.75"), a.getBalance());
        checkReceipt(receipt, "WITHDRAW", "75.25", "424.75");
        verify(history).save(any(Transaction.class));
    }

    @Test
    void exactWithdrawalCanReachZero() {
        Account a = account(1, "250.00");
        saveEntries();
        checkReceipt(service.withdraw(1L, new BigDecimal("250")), "WITHDRAW", "250.00", "0.00");
        assertEquals(new BigDecimal("0.00"), a.getBalance());
    }

    @Test
    void missingReceiverLeavesSenderAndHistoryUntouched() {
        Account a = account(1, "100.00");
        when(accounts.lockById(2L)).thenReturn(Optional.empty());
        assertThrows(AccountNotFoundException.class, () -> service.transfer(1L, 2L, BigDecimal.TEN));
        assertEquals(new BigDecimal("100.00"), a.getBalance());
        verifyNoInteractions(history);
    }

    @Test
    void reverseTransferLocksLowerIdFirstAndRecordsBothLegs() {
        Account sender = account(8, "60.00");
        Account receiver = account(2, "5.00");
        saveEntries();
        var entries = service.transfer(8L, 2L, new BigDecimal("12.50"));
        InOrder locks = inOrder(accounts);
        locks.verify(accounts).lockById(2L);
        locks.verify(accounts).lockById(8L);
        assertEquals(new BigDecimal("47.50"), sender.getBalance());
        assertEquals(new BigDecimal("17.50"), receiver.getBalance());
        assertEquals(2, entries.size());
        checkReceipt(entries.get(0), "TRANSFER_OUT", "12.50", "47.50");
        checkReceipt(entries.get(1), "TRANSFER_IN", "12.50", "17.50");
        assertEquals(entries.get(0).reference(), entries.get(1).reference());
        assertEquals(8L, entries.get(0).accountId());
        assertEquals(2L, entries.get(0).counterpartyId());
        assertEquals(2L, entries.get(1).accountId());
        assertEquals(8L, entries.get(1).counterpartyId());
        verify(history, times(2)).save(any(Transaction.class));
    }
}
