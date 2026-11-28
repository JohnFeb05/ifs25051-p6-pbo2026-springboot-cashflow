package org.delcom.ifs25051springbootcashflow.adapter.ai;

import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.repository.IFinanceAiService;

import java.util.List;

/**
 * Stub AI deterministik untuk unit test (tanpa jaringan).
 * Selalu mengembalikan daftar yang diberikan saat konstruksi.
 */
public class InMemoryFinanceAiService implements IFinanceAiService {
    private final List<AiGeneratedTransaction> result;
    private String lastPrompt;

    /** Stub dengan hasil bawaan: satu pemasukan dan satu pengeluaran. */
    public InMemoryFinanceAiService() {
        this(List.of(
                new AiGeneratedTransaction("Gaji bulanan", 5_000_000L, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan siang", 35_000L, TransactionType.EXPENSE)
        ));
    }

    public InMemoryFinanceAiService(List<AiGeneratedTransaction> result) {
        this.result = List.copyOf(result);
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        this.lastPrompt = prompt;
        return result;
    }

    /** Prompt terakhir yang diterima (untuk asersi di tes). */
    public String lastPrompt() {
        return lastPrompt;
    }
}
