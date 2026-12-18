#!/bin/bash
# Tes API loan-service. Pemakaian: ./test-api.sh [BASE_URL]
# Catatan: tes ini menambah data pengajuan baru ke database.
BASE="${1:-http://localhost:8090}"
PASS=0; FAIL=0
BODY=$(mktemp)

# call METHOD PATH [JSON]  -> isi $CODE dan file $BODY
call() {
  if [ -n "$3" ]; then
    CODE=$(curl -s -o "$BODY" -w "%{http_code}" -X "$1" "$BASE$2" -H "Content-Type: application/json" -d "$3")
  else
    CODE=$(curl -s -o "$BODY" -w "%{http_code}" -X "$1" "$BASE$2")
  fi
}
check() {  # nama, kondisi (0 = lulus)
  if [ "$2" -eq 0 ]; then echo "PASS  $1"; PASS=$((PASS+1))
  else echo "FAIL  $1  (HTTP $CODE) $(head -c 200 "$BODY")"; FAIL=$((FAIL+1)); fi
}
has() { grep -q "$1" "$BODY"; echo $?; }
is()  { [ "$CODE" = "$1" ]; echo $?; }

echo "== Tes API di $BASE =="

# 1. Disetujui (Sari, penghasilan 15 juta)
call POST /loans '{"accountNo":"1000000002","amount":12000000,"tenorMonth":12,"purpose":"Modal usaha"}'
check "POST /loans -> 201" "$(is 201)"
check "status APPROVED" "$(has '"status":"APPROVED"')"
check "ada loan_no berformat LN-" "$(has '"loan_no":"LN-')"
LOAN_NO=$(sed -E 's/.*"loan_no":"([^"]+)".*/\1/' "$BODY")

# 2. Detail dan jadwal
call GET "/loans/$LOAN_NO"
check "GET /loans/{loanNo} -> 200" "$(is 200)"
call GET "/loans/$LOAN_NO/schedule"
check "GET schedule -> 200" "$(is 200)"
ROWS=$(grep -o '"month"' "$BODY" | wc -l | tr -d ' ')
[ "$ROWS" = "12" ]; check "jadwal berisi 12 angsuran (dapat $ROWS)" $?
check "angsuran per bulan 1108000" "$(has '"total":1108000')"

# 3. Ditolak (Budi, pinjaman terlalu besar)
call POST /loans '{"accountNo":"1000000003","amount":200000000,"tenorMonth":12,"purpose":"Renovasi"}'
check "pinjaman besar -> 201" "$(is 201)"
check "status REJECTED" "$(has '"status":"REJECTED"')"
check "alasan melebihi 20x penghasilan" "$(has 'melebihi 20x')"
REJ_NO=$(sed -E 's/.*"loan_no":"([^"]+)".*/\1/' "$BODY")
call GET "/loans/$REJ_NO/schedule"
check "jadwal pinjaman ditolak -> 409" "$(is 409)"

# 4. Validasi dan data tidak ada
call POST /loans '{"accountNo":"12","amount":5,"tenorMonth":7,"purpose":""}'
check "validasi gagal -> 400" "$(is 400)"
check "pesan error memuat accountNo" "$(has 'accountNo')"
check "pesan error memuat tenorMonth" "$(has 'tenorMonth')"
call POST /loans '{"accountNo":"1000000002","amount":12000000,"tenorMonth":7,"purpose":"Tes"}'
check "tenor bukan kelipatan 6 -> 400" "$(is 400)"
call POST /loans '{"accountNo":"9999999999","amount":12000000,"tenorMonth":12,"purpose":"Tes"}'
check "nasabah tidak ada -> 404" "$(is 404)"
call GET /loans/LN-TIDAK-ADA
check "loan_no tidak ada -> 404" "$(is 404)"

# 5. Batas 40% penghasilan: ajukan terus sampai ada yang ditolak
REJECTED=1
for i in $(seq 1 10); do
  call POST /loans '{"accountNo":"1000000002","amount":12000000,"tenorMonth":12,"purpose":"Uji batas"}'
  if grep -q '"status":"REJECTED"' "$BODY"; then REJECTED=0; break; fi
done
check "batas angsuran 40% memicu REJECTED (percobaan ke-$i)" $REJECTED
check "alasan melebihi 40% penghasilan" "$(has 'melebihi 40%')"

# 6. Laporan
call GET /reports/status
check "GET /reports/status -> 200" "$(is 200)"
call GET /reports/top-borrowers
check "GET /reports/top-borrowers -> 200" "$(is 200)"
check "top borrowers memuat peringkat" "$(has '"rank"')"

rm -f "$BODY"
echo "== Hasil: $PASS lulus, $FAIL gagal =="
[ "$FAIL" -eq 0 ]
