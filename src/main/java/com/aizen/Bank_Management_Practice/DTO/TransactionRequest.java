package com.aizen.Bank_Management_Practice.DTO;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record TransactionRequest(
    @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal amount
) {}
