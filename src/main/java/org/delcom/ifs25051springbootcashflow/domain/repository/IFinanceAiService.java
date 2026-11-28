package org.delcom.ifs25051springbootcashflow.domain.repository;

import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;

import java.util.List;

/**
 * Port layanan AI: mengubah catatan keuangan bebas (teks) menjadi daftar transaksi usulan.
 * Implementasi (HTTP / stub) berada di layer adapter.
 */
public interface IFinanceAiService {
    /**
     * Menghasilkan daftar transaksi dari prompt teks bebas.
     *
     * @throws ValidationException bila layanan AI tidak terkonfigurasi, gagal dihubungi,
     *                             atau responsnya tidak dapat dibaca
     */
    List<AiGeneratedTransaction> generateTransactions(String prompt) throws ValidationException;
}
