package org.delcom.ifs25051springbootcashflow.domain.entity;

import java.util.Comparator;

/**
 * Kriteria pengurutan transaksi.
 * Setiap opsi membawa comparator dan label tampilannya sendiri sehingga logika pengurutan
 * terpusat di domain, bukan tersebar sebagai angka ajaib di view/use case.
 */
public enum SortOption {
    /** Transaksi terbaru di atas (default tampilan). */
    NEWEST_FIRST("Terbaru dulu",
            Comparator.comparing(Transaction::getCreatedAt).thenComparingInt(Transaction::getId).reversed()),

    /** Transaksi terlama di atas. */
    OLDEST_FIRST("Terlama dulu",
            Comparator.comparing(Transaction::getCreatedAt).thenComparingInt(Transaction::getId)),

    /** Jumlah dari terkecil ke terbesar. */
    AMOUNT_ASC("Jumlah: terkecil dulu", Comparator.comparingLong(Transaction::getAmount)),

    /** Jumlah dari terbesar ke terkecil. */
    AMOUNT_DESC("Jumlah: terbesar dulu", Comparator.comparingLong(Transaction::getAmount).reversed()),

    /** Pemasukan ditampilkan terlebih dahulu. */
    INCOME_FIRST("Pemasukan dulu",
            Comparator.comparing((Transaction t) -> t.getType() != TransactionType.INCOME)),

    /** Pengeluaran ditampilkan terlebih dahulu. */
    EXPENSE_FIRST("Pengeluaran dulu",
            Comparator.comparing((Transaction t) -> t.getType() != TransactionType.EXPENSE));

    private final String label;

    /** Comparator yang digunakan untuk mengurutkan daftar transaksi. */
    private final Comparator<Transaction> comparator;

    SortOption(String label, Comparator<Transaction> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    /** Label yang ditampilkan di UI. */
    public String label() {
        return label;
    }

    /** Mengembalikan comparator yang sesuai dengan opsi ini. */
    public Comparator<Transaction> comparator() {
        return comparator;
    }
}
