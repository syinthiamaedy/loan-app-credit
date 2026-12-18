package com.example.loan;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record LoanRequest(
        @NotBlank(message = "wajib diisi")
        @Pattern(regexp = "\\d{10}", message = "harus 10 digit angka")
        String accountNo,

        @NotNull(message = "wajib diisi")
        @DecimalMin(value = "1000000", message = "minimal 1.000.000")
        @DecimalMax(value = "500000000", message = "maksimal 500.000.000")
        @Digits(integer = 9, fraction = 2, message = "format nominal tidak valid")
        BigDecimal amount,

        @NotNull(message = "wajib diisi")
        @ValidTenor
        Integer tenorMonth,

        @NotBlank(message = "wajib diisi")
        @Size(max = 100, message = "maksimal 100 karakter")
        String purpose) {}
