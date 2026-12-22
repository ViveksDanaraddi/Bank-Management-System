package com.aizen.Bank_Management_Practice.DTO;

import jakarta.validation.constraints.*;

public record AccountRequest(
    @NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9-]{0,31}",
        message = "Use up to 32 letters, numbers or hyphens, starting with a letter or number.") String accountNumber,
    @NotBlank @Size(max = 32) String accountType,
    @NotNull @Positive Long customerId
) {}
