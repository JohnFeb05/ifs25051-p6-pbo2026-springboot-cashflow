package org.delcom.ifs25051springbootcashflow.usecase;

import org.delcom.ifs25051springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25051springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25051springbootcashflow.domain.repository.ITransactionRepository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Use case yang menangani logika bisnis catatan keuangan.
 * Tidak melakukan I/O UI; hanya memproses data dan melempar checked exception
 * domain jika operasi tidak valid atau data tidak ditemukan.
 * Semua operasi dibatasi pada transaksi milik pengguna yang bersangkutan.
 */
public class FinanceUseCase {
    /** Port repository yang di-inject dari luar (Dependency Inversion). */
    private final ITransactionRepository transactionRepository;

    public FinanceUseCase(ITransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /** Mengambil semua transaksi milik satu pengguna. */
    public List<Transaction> getTransactionsByUser(int userId) {
        return transactionRepository.findByUserId(userId);
    }

    /** Menambahkan pemasukan baru setelah validasi. */
    public Transaction addIncome(int userId, String description, long amount) throws ValidationException {
        return addTransaction(userId, description, amount, TransactionType.INCOME);
    }

    /** Menambahkan pengeluaran baru setelah validasi. */
    public Transaction addExpense(int userId, String description, long amount) throws ValidationException {
        return addTransaction(userId, description, amount, TransactionType.EXPENSE);
    }

    /** Menambahkan transaksi dengan jenis tertentu setelah validasi. */
    public Transaction addTransaction(int userId, String description, long amount, TransactionType type)
            throws ValidationException {
        validateDescription(description);
        validateAmount(amount);
        if (type == null) {
            throw new ValidationException("Jenis transaksi tidak valid");
        }
        return transactionRepository.save(userId, description.trim(), amount, type);
    }

    /**
     * Mengubah teks jumlah dari input pengguna menjadi angka.
     * Hanya angka bulat tanpa pemisah; spasi di tepi diabaikan.
     */
    public long parseAmount(String raw) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Jumlah tidak boleh kosong");
        }
        long amount;
        try {
            amount = Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("Jumlah harus berupa angka bulat", ex);
        }
        validateAmount(amount);
        return amount;
    }

    /**
     * Menghapus transaksi milik pengguna tertentu.
     */
    public void removeTransactionForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        Transaction transaction = requireOwnedTransaction(userId, id);
        if (!transactionRepository.deleteById(transaction.getId())) {
            throw new EntityNotFoundException(id);
        }
    }

    /**
     * Mengubah keterangan, jumlah, jenis, dan/atau bukti transaksi milik pengguna.
     * Parameter {@code null} berarti field tersebut tidak diubah
     * (kecuali {@code clearProof=true} untuk menghapus bukti).
     */
    public void updateTransactionForUser(
            int userId,
            int id,
            String description,
            Long amount,
            TransactionType type,
            String proofPath,
            boolean clearProof
    ) throws EntityNotFoundException, ValidationException {
        Transaction transaction = requireOwnedTransaction(userId, id);
        if (description != null) {
            validateDescription(description);
            transaction.changeDescription(description.trim());
        }
        if (amount != null) {
            validateAmount(amount);
            transaction.changeAmount(amount);
        }
        if (type != null) {
            transaction.changeType(type);
        }
        if (clearProof) {
            transaction.changeProofPath(null);
        } else if (proofPath != null) {
            transaction.changeProofPath(proofPath);
        }
        transactionRepository.update(transaction);
    }

    /** Mencari transaksi pengguna yang keterangannya mengandung kata kunci (case-insensitive). */
    public List<Transaction> searchTransactions(int userId, String keyword) {
        String lowerKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return transactionRepository.findByUserId(userId).stream()
                .filter(t -> t.getDescription().toLowerCase(Locale.ROOT).contains(lowerKeyword))
                .toList();
    }

    /** Mengurutkan transaksi pengguna sesuai kriteria {@link SortOption} yang dipilih. */
    public List<Transaction> sortTransactions(int userId, SortOption option) {
        return transactionRepository.findByUserId(userId).stream()
                .sorted(option.comparator())
                .toList();
    }

    /**
     * Mencari berdasarkan kata kunci lalu mengurutkan hasilnya.
     * Kata kunci kosong berarti semua transaksi; opsi {@code null} berarti urutan asli.
     */
    public List<Transaction> findTransactions(int userId, String keyword, SortOption option) {
        List<Transaction> result = searchTransactions(userId, keyword);
        if (option == null) {
            return result;
        }
        return result.stream().sorted(option.comparator()).toList();
    }

    /** Daftar transaksi pengguna dengan urutan default: terbaru di atas. */
    public List<Transaction> listTransactions(int userId) {
        return transactionRepository.findByUserId(userId).stream()
                .sorted(SortOption.NEWEST_FIRST.comparator())
                .toList();
    }

    /**
     * Mencari berdasarkan kata kunci, menyaring jenis transaksi, lalu mengurutkan.
     * Filter {@code null} sama dengan {@code ALL}; opsi urut {@code null} berarti terbaru di atas.
     */
    public List<Transaction> findTransactions(
            int userId,
            String keyword,
            TransactionTypeFilter filter,
            SortOption option
    ) {
        TransactionTypeFilter effectiveFilter = filter == null ? TransactionTypeFilter.ALL : filter;
        SortOption effectiveOption = option == null ? SortOption.NEWEST_FIRST : option;
        return searchTransactions(userId, keyword).stream()
                .filter(effectiveFilter::matches)
                .sorted(effectiveOption.comparator())
                .toList();
    }

    /** Total seluruh pemasukan milik pengguna. */
    public long getTotalIncome(int userId) {
        return totalOf(userId, TransactionType.INCOME);
    }

    /** Total seluruh pengeluaran milik pengguna. */
    public long getTotalExpense(int userId) {
        return totalOf(userId, TransactionType.EXPENSE);
    }

    /** Saldo = total pemasukan dikurangi total pengeluaran. */
    public long getBalance(int userId) {
        return getTotalIncome(userId) - getTotalExpense(userId);
    }

    private long totalOf(int userId, TransactionType type) {
        return transactionRepository.findByUserId(userId).stream()
                .filter(t -> t.getType() == type)
                .mapToLong(Transaction::getAmount)
                .sum();
    }

    private Transaction requireOwnedTransaction(int userId, int id)
            throws EntityNotFoundException, ValidationException {
        if (id <= 0) {
            throw new ValidationException("ID tidak valid");
        }
        Optional<Transaction> found = transactionRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException(id);
        }
        Transaction transaction = found.get();
        if (transaction.getUserId() != userId) {
            throw new ValidationException("Transaksi tidak milik pengguna ini");
        }
        return transaction;
    }

    private void validateDescription(String description) throws ValidationException {
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Keterangan tidak boleh kosong");
        }
    }

    private void validateAmount(long amount) throws ValidationException {
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0");
        }
    }
}
