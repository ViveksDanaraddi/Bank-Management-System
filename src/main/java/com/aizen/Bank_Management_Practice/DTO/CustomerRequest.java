package com.aizen.Bank_Management_Practice.DTO;

import jakarta.validation.constraints.*;

public record CustomerRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Pattern(regexp = "[+]?[0-9]{7,15}", message = "Enter 7 to 15 digits with an optional + prefix.") String phone
) {}
