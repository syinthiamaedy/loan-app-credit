package com.example.loan;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class LoanController {
    private final LoanService service;

    public LoanController(LoanService service) { this.service = service; }

    @PostMapping("/loans")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> apply(@Valid @RequestBody LoanRequest request) { return service.apply(request); }

    @GetMapping("/loans/{loanNo}")
    public Map<String, Object> find(@PathVariable String loanNo) { return service.find(loanNo); }

    @GetMapping("/loans/{loanNo}/schedule")
    public List<LoanService.Installment> schedule(@PathVariable String loanNo) { return service.scheduleOf(loanNo); }

    @GetMapping("/reports/status")
    public List<Map<String, Object>> status() { return service.statusSummary(); }

    @GetMapping("/reports/top-borrowers")
    public List<Map<String, Object>> topBorrowers() { return service.topBorrowers(); }
}
