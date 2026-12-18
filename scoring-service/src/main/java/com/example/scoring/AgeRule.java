package com.example.scoring;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class AgeRule implements EligibilityRule {
    public boolean passes(ScoreRequest r) {
        return r.age() >= 21 && r.age() * 12 + r.tenorMonth() <= 60 * 12;
    }
    public String rejectReason() { return "Usia di bawah 21 atau melewati 60 saat lunas"; }
}
