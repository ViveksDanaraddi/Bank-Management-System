package com.aizen.Bank_Management_Practice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import com.aizen.Bank_Management_Practice.entity.Account;
import com.aizen.Bank_Management_Practice.exception.*;
import com.aizen.Bank_Management_Practice.repository.*;
import com.aizen.Bank_Management_Practice.service.TransactionService;

class BankManagementPracticeApplicationTests {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final TransactionService service = new TransactionService(transactions, accounts);

    @Test void rejectsInvalidAmountsBeforeLocking() {
        for (String value : new String[]{"0", "-1", "0.005"}) {
            assertThrows(InvalidAmountException.class, () -> service.deposit(1L, new BigDecimal(value)));
        }
        verifyNoInteractions(accounts, transactions);
    }

    @Test void rejectsOverdraftWithoutWriting() {
        Account account = new Account();
        when(accounts.lockById(1L)).thenReturn(Optional.of(account));
        assertThrows(InsufficientBalanceException.class, () -> service.withdraw(1L, BigDecimal.ONE));
        assertEquals(new BigDecimal("0.00"), account.getBalance());
        verifyNoInteractions(transactions);
    }

    @Test void rejectsSelfTransfer() {
        assertThrows(InvalidAmountException.class, () -> service.transfer(1L, 1L, BigDecimal.ONE));
        verifyNoInteractions(accounts, transactions);
    }
}
