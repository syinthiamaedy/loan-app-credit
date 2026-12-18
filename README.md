# Pengajuan Kredit (Loan Application)

Project perbankan sederhana: nasabah mengajukan pinjaman, request divalidasi, kelayakan dinilai,
lalu pinjaman yang disetujui memiliki jadwal angsuran. Bunga flat 0,9% per bulan (angka contoh).

`client -> loan-service (8090) -> scoring-service (8091, internal)`, data di PostgreSQL.

## Controller dan fungsinya
| Controller | Endpoint | Fungsi |
|---|---|---|
| LoanController | POST /loans | Mengajukan pinjaman (divalidasi lalu dinilai) |
| LoanController | GET /loans/{loanNo} | Melihat detail dan status pengajuan |
| LoanController | GET /loans/{loanNo}/schedule | Jadwal angsuran pinjaman APPROVED |
| LoanController | GET /reports/status | Jumlah dan persentase per status |
| LoanController | GET /reports/top-borrowers | 10 peminjam terbesar dan rasio angsuran |
| ScoringController | POST /score | Menilai kelayakan (dipanggil loan-service) |

ValidationHandler bukan endpoint; ia mengubah error validasi menjadi respons 400.

## Tabel database
| Tabel | Jenis | Isi |
|---|---|---|
| customers | master | account_no (PK), name, birth_date, monthly_income |
| loans | transaksi | id (PK), loan_no (unik, format LN-YYYYMMDD-000001), account_no (FK), amount, tenor_month, installment, purpose, status, reasons, created_at |

Satu nasabah bisa punya banyak pengajuan (relasi 1 ke banyak).
Kedua tabel dibuat otomatis dari `schema.sql`, dan 3 nasabah contoh diisi dari `data.sql`.
Nasabah harus sudah ada di `customers` sebelum mengajukan pinjaman; kalau tidak, responsnya 404.
Belum ada endpoint untuk menambah nasabah. Penambahan dilakukan lewat SQL.
Pengajuan APPROVED maupun REJECTED sama-sama disimpan di `loans`.

## Validasi request
| Field | Aturan |
|---|---|
| accountNo | wajib, 10 digit angka |
| amount | wajib, 1.000.000 - 500.000.000, maksimal 2 desimal |
| tenorMonth | wajib, 6-60, kelipatan 6 (validator sendiri: @ValidTenor) |
| purpose | wajib, maksimal 100 karakter |

## Aturan kelayakan
Total angsuran <= 40% penghasilan, pinjaman <= 20x penghasilan, usia >= 21 dan <= 60 saat lunas.

## Kompetensi
- Spring IoC: `List<EligibilityRule>` di ScoringController, constructor injection
- Java Stream: penilaian aturan, jadwal angsuran (IntStream), pemetaan error validasi
- Native SQL: CTE, window function, JOIN, row lock (LoanService)
- Microservices dan container: 2 service, Dockerfile, Docker Compose

## Menjalankan
    docker compose up --build
    # Podman: podman compose up --build -d
Unit test: `cd scoring-service && mvn test`.
Nasabah contoh: 1000000001, 1000000002, 1000000003.
Import `loan-app.postman_collection.json` ke Postman.

## Tes API otomatis
    ./test-api.sh                      # default http://localhost:8090
    ./test-api.sh http://IP-SERVER:8090
Skrip menjalankan curl untuk semua skenario (disetujui, ditolak, validasi, 404, laporan) dan mencetak PASS/FAIL.
Tes ini menambah data pengajuan ke database.
