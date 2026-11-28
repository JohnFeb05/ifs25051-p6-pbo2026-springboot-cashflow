package org.delcom.ifs25051springbootcashflow.usecase;

import org.delcom.ifs25051springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25051springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceUseCaseTest {

    private static final int USER = 1;
    private static final int OTHER_USER = 2;

    private FinanceUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new FinanceUseCase(new TransactionRepository());
    }

    @Test
    void addIncomeAndExpenseTrimDescriptionAndSetType() throws Exception {
        Transaction income = useCase.addIncome(USER, "  Gaji  ", 5_000_000L);
        Transaction expense = useCase.addExpense(USER, "Makan", 25_000L);
        assertEquals("Gaji", income.getDescription());
        assertEquals(TransactionType.INCOME, income.getType());
        assertEquals(TransactionType.EXPENSE, expense.getType());
        assertEquals(2, useCase.getTransactionsByUser(USER).size());
    }

    @Test
    void addTransactionRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> useCase.addIncome(USER, "   ", 100L));
        assertThrows(ValidationException.class, () -> useCase.addIncome(USER, null, 100L));
        assertThrows(ValidationException.class, () -> useCase.addIncome(USER, "Gaji", 0L));
        assertThrows(ValidationException.class, () -> useCase.addExpense(USER, "Makan", -5L));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "Gaji", 100L, null));
        assertTrue(useCase.getTransactionsByUser(USER).isEmpty());
    }

    @Test
    void parseAmountAcceptsPositiveWholeNumbers() throws Exception {
        assertEquals(1_000_000L, useCase.parseAmount("1000000"));
        assertEquals(250L, useCase.parseAmount("  250  "));
    }

    @Test
    void parseAmountRejectsBlankNonNumericAndNonPositive() {
        assertThrows(ValidationException.class, () -> useCase.parseAmount(null));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("  "));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("abc"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("12.5"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("0"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("-100"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("99999999999999999999"));
    }

    @Test
    void balanceIsIncomeMinusExpenseAndScopedPerUser() throws Exception {
        useCase.addIncome(USER, "Gaji", 5_000_000L);
        useCase.addExpense(USER, "Makan", 25_000L);
        useCase.addIncome(OTHER_USER, "Bonus", 999L);
        assertEquals(5_000_000L, useCase.getTotalIncome(USER));
        assertEquals(25_000L, useCase.getTotalExpense(USER));
        assertEquals(4_975_000L, useCase.getBalance(USER));
        assertEquals(999L, useCase.getBalance(OTHER_USER));
        assertEquals(0L, useCase.getBalance(99));
    }

    @Test
    void balanceCanBeNegativeAndFollowsDeletion() throws Exception {
        useCase.addExpense(USER, "Sewa", 700L);
        Transaction income = useCase.addIncome(USER, "Gaji", 500L);
        assertEquals(-200L, useCase.getBalance(USER));
        useCase.removeTransactionForUser(USER, income.getId());
        assertEquals(-700L, useCase.getBalance(USER));
    }

    @Test
    void removeEnforcesOwnershipAndExistence() throws Exception {
        Transaction t = useCase.addIncome(USER, "Gaji", 100L);
        assertThrows(ValidationException.class, () -> useCase.removeTransactionForUser(OTHER_USER, t.getId()));
        assertThrows(ValidationException.class, () -> useCase.removeTransactionForUser(USER, 0));
        assertThrows(ValidationException.class, () -> useCase.removeTransactionForUser(USER, -3));
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> useCase.removeTransactionForUser(USER, 999));
        assertEquals(999, ex.getId());
        useCase.removeTransactionForUser(USER, t.getId());
        assertTrue(useCase.getTransactionsByUser(USER).isEmpty());
    }

    @Test
    void updateChangesOnlyProvidedFields() throws Exception {
        Transaction t = useCase.addIncome(USER, "Gaji", 100L);
        useCase.updateTransactionForUser(USER, t.getId(), " Gaji Bulanan ", 250L, TransactionType.EXPENSE,
                "proofs/a.png", false);
        assertEquals("Gaji Bulanan", t.getDescription());
        assertEquals(250L, t.getAmount());
        assertEquals(TransactionType.EXPENSE, t.getType());
        assertEquals("proofs/a.png", t.getProofPath());

        useCase.updateTransactionForUser(USER, t.getId(), null, null, null, null, false);
        assertEquals("Gaji Bulanan", t.getDescription());
        assertEquals(250L, t.getAmount());
        assertEquals("proofs/a.png", t.getProofPath());

        useCase.updateTransactionForUser(USER, t.getId(), null, null, null, "proofs/ignored.png", true);
        assertNull(t.getProofPath());
    }

    @Test
    void updateValidatesAndEnforcesOwnership() throws Exception {
        Transaction t = useCase.addIncome(USER, "Gaji", 100L);
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(USER, t.getId(), "  ", null, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(USER, t.getId(), null, 0L, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(OTHER_USER, t.getId(), "X", null, null, null, false));
        assertThrows(EntityNotFoundException.class,
                () -> useCase.updateTransactionForUser(USER, 404, "X", null, null, null, false));
        assertEquals("Gaji", t.getDescription());
    }

    @Test
    void searchIsCaseInsensitiveAndScopedToUser() throws Exception {
        useCase.addExpense(USER, "Makan Siang", 30L);
        useCase.addExpense(USER, "Bensin", 50L);
        useCase.addExpense(OTHER_USER, "Makan Malam", 40L);
        List<Transaction> found = useCase.searchTransactions(USER, "MAKAN");
        assertEquals(1, found.size());
        assertEquals("Makan Siang", found.get(0).getDescription());
        assertEquals(2, useCase.searchTransactions(USER, null).size());
        assertEquals(0, useCase.searchTransactions(USER, "tidak ada").size());
    }

    @Test
    void sortUsesSelectedOptionAndDoesNotMutateStorage() throws Exception {
        useCase.addIncome(USER, "A", 300L);
        useCase.addExpense(USER, "B", 100L);
        useCase.addIncome(USER, "C", 200L);
        assertEquals(List.of("B", "C", "A"), descriptions(useCase.sortTransactions(USER, SortOption.AMOUNT_ASC)));
        assertEquals(List.of("A", "C", "B"), descriptions(useCase.sortTransactions(USER, SortOption.AMOUNT_DESC)));
        assertEquals(List.of("B", "A", "C"), descriptions(useCase.sortTransactions(USER, SortOption.EXPENSE_FIRST)));
        assertEquals(List.of("A", "C", "B"), descriptions(useCase.sortTransactions(USER, SortOption.INCOME_FIRST)));
        assertEquals(List.of("A", "B", "C"), descriptions(useCase.getTransactionsByUser(USER)));
    }

    @Test
    void findTransactionsCombinesSearchAndSort() throws Exception {
        useCase.addExpense(USER, "Makan A", 300L);
        useCase.addExpense(USER, "Makan B", 100L);
        useCase.addIncome(USER, "Gaji", 900L);
        assertEquals(List.of("Makan B", "Makan A"),
                descriptions(useCase.findTransactions(USER, "makan", SortOption.AMOUNT_ASC)));
        assertEquals(List.of("Makan A", "Makan B", "Gaji"),
                descriptions(useCase.findTransactions(USER, "", null)));
        assertEquals(List.of("Gaji", "Makan A", "Makan B"),
                descriptions(useCase.findTransactions(USER, null, SortOption.INCOME_FIRST)));
    }

    @Test
    void removeReportsNotFoundWhenRepositoryCannotDelete() throws Exception {
        TransactionRepository stubborn = new TransactionRepository() {
            @Override
            public boolean deleteById(Integer id) {
                return false;
            }
        };
        FinanceUseCase stubbornUseCase = new FinanceUseCase(stubborn);
        Transaction t = stubbornUseCase.addIncome(USER, "Gaji", 100L);
        assertThrows(EntityNotFoundException.class,
                () -> stubbornUseCase.removeTransactionForUser(USER, t.getId()));
    }

    private static List<String> descriptions(List<Transaction> list) {
        return list.stream().map(Transaction::getDescription).toList();
    }
}
