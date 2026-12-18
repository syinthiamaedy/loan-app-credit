package com.example.scoring;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RuleTest {
    private ScoreRequest request(long installment, int age) {
        return new ScoreRequest(BigDecimal.valueOf(10_000_000), 12, BigDecimal.valueOf(5_000_000),
                BigDecimal.valueOf(installment), age);
    }

    @Test
    void installmentLimitIs40Percent() {
        assertTrue(new InstallmentRatioRule().passes(request(2_000_000, 30)));
        assertFalse(new InstallmentRatioRule().passes(request(2_000_001, 30)));
    }

    @Test
    void ageAtMaturityIsLimited() {
        assertTrue(new AgeRule().passes(request(0, 59)));
        assertFalse(new AgeRule().passes(request(0, 60)));
    }
}
