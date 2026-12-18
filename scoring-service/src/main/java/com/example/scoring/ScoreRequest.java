package com.example.scoring;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ScoreRequest(
        @NotNull @Positive BigDecimal amount,
        @Min(1) int tenorMonth,
        @NotNull @Positive BigDecimal monthlyIncome,
        @NotNull @PositiveOrZero BigDecimal totalInstallment,
        @Min(0) int age) {}
