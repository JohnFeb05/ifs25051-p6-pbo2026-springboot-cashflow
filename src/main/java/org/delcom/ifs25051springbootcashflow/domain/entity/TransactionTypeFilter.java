package org.delcom.ifs25051springbootcashflow.domain.entity;

/**
 * Filter jenis transaksi untuk daftar catatan keuangan.
 */
public enum TransactionTypeFilter {
    /** Semua jenis transaksi. */
    ALL("Semua jenis"),

    /** Hanya pemasukan. */
    INCOME("Pemasukan"),

    /** Hanya pengeluaran. */
    EXPENSE("Pengeluaran");

    private final String label;

    TransactionTypeFilter(String label) {
        this.label = label;
    }

    /** Label yang ditampilkan di UI. */
    public String label() {
        return label;
    }

    /** Apakah transaksi lolos filter ini. */
    public boolean matches(Transaction transaction) {
        return switch (this) {
            case ALL -> true;
            case INCOME -> transaction.isIncome();
            case EXPENSE -> transaction.isExpense();
        };
    }
}
