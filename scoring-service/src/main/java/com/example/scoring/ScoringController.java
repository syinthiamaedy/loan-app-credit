package com.example.scoring;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class ScoringController {
    private final List<EligibilityRule> rules;

    public ScoringController(List<EligibilityRule> rules) { this.rules = rules; }

    @PostMapping("/score")
    public ScoreResult score(@Valid @RequestBody ScoreRequest request) {
        var reasons = rules.stream()
                .filter(rule -> !rule.passes(request))
                .map(EligibilityRule::rejectReason)
                .sorted()
                .toList();
        return new ScoreResult(reasons.isEmpty() ? "APPROVED" : "REJECTED", reasons);
    }
}
