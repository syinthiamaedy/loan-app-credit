package com.example.scoring;

public interface EligibilityRule {
    boolean passes(ScoreRequest request);
    String rejectReason();
}
