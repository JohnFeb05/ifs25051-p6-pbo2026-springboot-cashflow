package org.delcom.ifs25051springbootcashflow.domain.entity;

/**
 * Hasil generasi AI yang masih berupa usulan (belum disimpan ke database).
 *
 * @param description keterangan transaksi
 * @param amount      jumlah uang (harus positif)
 * @param type        jenis transaksi
 */
public record AiGeneratedTransaction(String description, long amount, TransactionType type) {

    /** Usulan valid bila keterangan terisi, jumlah positif, dan jenis diketahui. */
    public boolean isValid() {
        return description != null && !description.isBlank() && amount > 0 && type != null;
    }
}
