package com.example.scoring;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class InstallmentRatioRule implements EligibilityRule {
    public boolean passes(ScoreRequest r) {
        return r.totalInstallment().compareTo(r.monthlyIncome().multiply(new BigDecimal("0.40"))) <= 0;
    }
    public String rejectReason() { return "Total angsuran melebihi 40% penghasilan"; }
}
