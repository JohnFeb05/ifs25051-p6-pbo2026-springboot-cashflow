package org.delcom.ifs25051springbootcashflow.usecase;

import org.delcom.ifs25051springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25051springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25051springbootcashflow.domain.repository.IFinanceAiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FinanceAiUseCaseTest {

    private TransactionRepository repository;
    private InMemoryFinanceAiService ai;
    private FinanceAiUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new TransactionRepository();
        ai = new InMemoryFinanceAiService();
        useCase = new FinanceAiUseCase(ai, repository);
    }

    @Test
    void generateRejectsBlankPrompt() {
        assertThrows(ValidationException.class, () -> useCase.generateTransactions(null));
        assertThrows(ValidationException.class, () -> useCase.generateTransactions("   "));
    }

    @Test
    void generateTrimsPromptAndReturnsValidItems() throws Exception {
        List<AiGeneratedTransaction> result = useCase.generateTransactions("  gaji 5 juta  ");
        assertEquals("gaji 5 juta", ai.lastPrompt());
        assertEquals(2, result.size());
    }

    @Test
    void generateHandlesNullAndEmptyResults() {
        IFinanceAiService nullService = prompt -> null;
        assertThrows(ValidationException.class,
                () -> new FinanceAiUseCase(nullService, repository).generateTransactions("x"));
        IFinanceAiService mixedService = prompt -> java.util.Arrays.asList(
                null, new AiGeneratedTransaction("", 10L, TransactionType.INCOME));
        assertThrows(ValidationException.class,
                () -> new FinanceAiUseCase(mixedService, repository).generateTransactions("x"));
        IFinanceAiService partial = prompt -> java.util.Arrays.asList(
                null, new AiGeneratedTransaction("Kopi", 15_000L, TransactionType.EXPENSE));
        try {
            assertEquals(1, new FinanceAiUseCase(partial, repository).generateTransactions("x").size());
        } catch (ValidationException ex) {
            throw new AssertionError(ex);
        }
    }

    @Test
    void saveGeneratedPersistsAllItemsForUser() throws Exception {
        List<Transaction> saved = useCase.saveGeneratedTransactions(7, List.of(
                new AiGeneratedTransaction("  Gaji  ", 5_000_000L, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan", 35_000L, TransactionType.EXPENSE)));
        assertEquals(2, saved.size());
        assertEquals("Gaji", saved.get(0).getDescription());
        assertEquals(2, repository.findByUserId(7).size());
    }

    @Test
    void saveGeneratedIsAllOrNothing() {
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(7, null));
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(7, List.of()));
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(7, java.util.Arrays.asList(
                new AiGeneratedTransaction("Gaji", 100L, TransactionType.INCOME), null)));
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(7, List.of(
                new AiGeneratedTransaction("Gaji", 100L, TransactionType.INCOME),
                new AiGeneratedTransaction("Salah", -1L, TransactionType.EXPENSE))));
        assertEquals(0, repository.findByUserId(7).size());
    }

    @Test
    void financeUseCaseListAndFilterByType() throws Exception {
        FinanceUseCase finance = new FinanceUseCase(repository);
        finance.addIncome(1, "Gaji", 1_000L);
        finance.addExpense(1, "Makan", 200L);
        assertEquals(2, finance.listTransactions(1).size());
        assertEquals(1, finance.findTransactions(1, "", TransactionTypeFilter.INCOME, SortOption.AMOUNT_ASC).size());
        assertEquals(1, finance.findTransactions(1, "", TransactionTypeFilter.EXPENSE, null).size());
        assertEquals(2, finance.findTransactions(1, null, null, null).size());
    }
}
