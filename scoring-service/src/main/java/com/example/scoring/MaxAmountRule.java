package com.example.scoring;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class MaxAmountRule implements EligibilityRule {
    public boolean passes(ScoreRequest r) {
        return r.amount().compareTo(r.monthlyIncome().multiply(BigDecimal.valueOf(20))) <= 0;
    }
    public String rejectReason() { return "Pinjaman melebihi 20x penghasilan"; }
}
