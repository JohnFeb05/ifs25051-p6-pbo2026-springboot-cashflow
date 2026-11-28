package org.delcom.ifs25051springbootcashflow.usecase;

import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25051springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25051springbootcashflow.domain.repository.ITransactionRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Use case integrasi AI: menghasilkan usulan transaksi dari prompt, lalu menyimpannya.
 * Tidak mengimpor komponen UI maupun HTTP; semua lewat port.
 */
public class FinanceAiUseCase {
    private final IFinanceAiService aiService;
    private final ITransactionRepository transactionRepository;

    public FinanceAiUseCase(IFinanceAiService aiService, ITransactionRepository transactionRepository) {
        this.aiService = aiService;
        this.transactionRepository = transactionRepository;
    }

    /**
     * Meminta AI membuat usulan transaksi. Usulan yang tidak valid dibuang;
     * bila tidak ada yang tersisa, dilempar {@link ValidationException}.
     */
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws ValidationException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        List<AiGeneratedTransaction> raw = aiService.generateTransactions(prompt.trim());
        List<AiGeneratedTransaction> valid = raw == null
                ? List.of()
                : raw.stream().filter(item -> item != null && item.isValid()).toList();
        if (valid.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan transaksi yang valid. Coba perjelas prompt Anda.");
        }
        return valid;
    }

    /**
     * Menyimpan usulan AI sebagai transaksi milik pengguna.
     * Seluruh usulan divalidasi dulu agar tidak ada yang tersimpan sebagian.
     */
    public List<Transaction> saveGeneratedTransactions(int userId, List<AiGeneratedTransaction> items)
            throws ValidationException {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada transaksi untuk disimpan");
        }
        for (AiGeneratedTransaction item : items) {
            if (item == null || !item.isValid()) {
                throw new ValidationException("Terdapat transaksi AI yang tidak valid");
            }
        }
        List<Transaction> saved = new ArrayList<>();
        for (AiGeneratedTransaction item : items) {
            saved.add(transactionRepository.save(userId, item.description().trim(), item.amount(), item.type()));
        }
        return saved;
    }
}
