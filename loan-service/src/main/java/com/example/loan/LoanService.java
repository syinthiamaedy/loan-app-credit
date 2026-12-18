package com.example.loan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LoanService {
    private static final BigDecimal MONTHLY_RATE = new BigDecimal("0.009"); // bunga flat 0,9% per bulan

    record ScoreResult(String status, List<String> reasons) {}
    public record Installment(int month, BigDecimal principal, BigDecimal interest, BigDecimal total) {}

    private final NamedParameterJdbcTemplate jdbc;
    private final RestClient scoring;

    public LoanService(NamedParameterJdbcTemplate jdbc, @Value("${scoring.url}") String url) {
        this.jdbc = jdbc;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.scoring = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @Transactional
    public Map<String, Object> apply(LoanRequest req) {
        // kunci nasabah agar pengajuan paralel tidak melewati batas angsuran
        var customers = jdbc.queryForList(
                "SELECT birth_date, monthly_income FROM customers WHERE account_no = :acc FOR UPDATE",
                Map.of("acc", req.accountNo()));
        if (customers.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nasabah tidak ditemukan");
        }
        var customer = customers.getFirst();
        var active = jdbc.queryForObject("""
                SELECT COALESCE(SUM(installment), 0) FROM loans
                WHERE account_no = :acc AND status = 'APPROVED'
                """, Map.of("acc", req.accountNo()), BigDecimal.class);

        var installment = schedule(req.amount(), req.tenorMonth()).getFirst().total();
        int age = Period.between(((java.sql.Date) customer.get("birth_date")).toLocalDate(), LocalDate.now()).getYears();
        var result = score(Map.of("amount", req.amount(), "tenorMonth", req.tenorMonth(),
                "monthlyIncome", customer.get("monthly_income"),
                "totalInstallment", active.add(installment), "age", age));

        var params = new HashMap<String, Object>();
        params.put("acc", req.accountNo());
        params.put("amount", req.amount());
        params.put("tenor", req.tenorMonth());
        params.put("installment", installment);
        params.put("purpose", req.purpose());
        params.put("status", result.status());
        params.put("reasons", String.join("; ", result.reasons()));
        return jdbc.queryForMap("""
                INSERT INTO loans (account_no, amount, tenor_month, installment, purpose, status, reasons)
                VALUES (:acc, :amount, :tenor, :installment, :purpose, :status, :reasons)
                RETURNING *
                """, params);
    }

    private ScoreResult score(Map<String, Object> body) {
        try {
            return scoring.post().uri("/score").body(body).retrieve().body(ScoreResult.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Scoring service tidak tersedia");
        }
    }

    public Map<String, Object> find(String loanNo) {
        return jdbc.queryForList("SELECT * FROM loans WHERE loan_no = :loanNo", Map.of("loanNo", loanNo)).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pinjaman tidak ditemukan"));
    }

    public List<Installment> scheduleOf(String loanNo) {
        var loan = find(loanNo);
        if (!"APPROVED".equals(loan.get("status"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pinjaman tidak disetujui");
        }
        return schedule((BigDecimal) loan.get("amount"), (Integer) loan.get("tenor_month"));
    }

    static List<Installment> schedule(BigDecimal amount, int tenor) {
        var principal = amount.divide(BigDecimal.valueOf(tenor), 2, RoundingMode.DOWN);
        var interest = amount.multiply(MONTHLY_RATE).setScale(2, RoundingMode.HALF_UP);
        var last = amount.subtract(principal.multiply(BigDecimal.valueOf(tenor - 1)));
        return IntStream.rangeClosed(1, tenor)
                .mapToObj(m -> {
                    var p = m == tenor ? last : principal;
                    return new Installment(m, p, interest, p.add(interest));
                })
                .toList();
    }

    /** CTE + window function: komposisi status pengajuan. */
    public List<Map<String, Object>> statusSummary() {
        return jdbc.queryForList("""
                WITH s AS (
                    SELECT status, COUNT(*) AS total, SUM(amount) AS total_amount
                    FROM loans GROUP BY status
                )
                SELECT status, total, total_amount,
                       ROUND(100.0 * total / SUM(total) OVER (), 2) AS percentage
                FROM s ORDER BY total DESC
                """, Map.of());
    }

    /** JOIN + agregasi + DENSE_RANK: peminjam terbesar. */
    public List<Map<String, Object>> topBorrowers() {
        return jdbc.queryForList("""
                SELECT DENSE_RANK() OVER (ORDER BY SUM(l.amount) DESC) AS rank,
                       c.account_no, c.name,
                       SUM(l.amount) AS total_loan,
                       ROUND(100 * SUM(l.installment) / c.monthly_income, 2) AS installment_ratio
                FROM customers c
                JOIN loans l ON l.account_no = c.account_no AND l.status = 'APPROVED'
                GROUP BY c.account_no, c.name, c.monthly_income
                ORDER BY rank
                LIMIT 10
                """, Map.of());
    }
}
