# Cashflow (P5 PBO 2026, JDBC)

Aplikasi pencatat keuangan pribadi: Spring Boot 4.1.2, Vaadin 25.3.4, JDBC + PostgreSQL, Java 25,
dengan Clean Architecture (domain, usecase, adapter, framework).

## Menjalankan

1. Buat database kosong (tabel dibuat otomatis saat aplikasi start):
   ```sql
   CREATE DATABASE pbo2026_cashflow;
   ```
2. Salin `.env.example` menjadi `.env`, lalu isi `DB_USERNAME` dan `DB_PASSWORD` sesuai PostgreSQL Anda.
3. Jalankan:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   atau build JAR:
   ```powershell
   .\mvnw.cmd clean package -Pproduction
   java -jar target\ifs25051-p6-pbo2026-springboot-cashflow-0.0.1-SNAPSHOT.jar
   ```
4. Buka http://localhost:8080 dan login sebagai admin (`ROOT_USERNAME` / `ROOT_PASSWORD` di `.env`).

## Rute

| Rute | Akses |
|---|---|
| `/login`, `/register` | Publik |
| `/` (Cashflow Saya), `/profile` | USER dan ADMIN |
| `/users`, `/user-transactions/{id}` | ADMIN saja (hanya baca) |

## Aturan bisnis

- Jumlah harus bilangan bulat lebih dari 0; keterangan tidak boleh kosong.
- Saldo = total pemasukan - total pengeluaran (bisa negatif).
- Pengguna hanya dapat melihat, mengubah, dan menghapus transaksinya sendiri.
- Format uang: `Rp 1,000,000.00`.

## Tes

```powershell
.\mvnw.cmd clean verify
```
Tes memakai H2 in-memory lewat `src/test/resources/application-test.yaml` (tidak butuh PostgreSQL).
