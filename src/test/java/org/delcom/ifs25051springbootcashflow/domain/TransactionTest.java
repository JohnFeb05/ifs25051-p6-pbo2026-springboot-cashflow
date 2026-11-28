package org.delcom.ifs25051springbootcashflow.domain;

import org.delcom.ifs25051springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionTest {

    @Test
    void constructorSetsFieldsAndDefaults() {
        Transaction t = new Transaction(1, 7, "Gaji", 5_000_000L, TransactionType.INCOME);
        assertEquals(1, t.getId());
        assertEquals(7, t.getUserId());
        assertEquals("Gaji", t.getDescription());
        assertEquals(5_000_000L, t.getAmount());
        assertEquals(TransactionType.INCOME, t.getType());
        assertNull(t.getProofPath());
        assertNotNull(t.getCreatedAt());
    }

    @Test
    void fullConstructorKeepsProofAndTimestamp() {
        LocalDateTime time = LocalDateTime.of(2026, 11, 12, 10, 30);
        Transaction t = new Transaction(2, 3, "Makan", 25_000L, TransactionType.EXPENSE, "proofs/a.png", time);
        assertEquals("proofs/a.png", t.getProofPath());
        assertEquals(time, t.getCreatedAt());
    }

    @Test
    void typeFlagsAndSignedAmount() {
        Transaction income = new Transaction(1, 1, "Gaji", 100L, TransactionType.INCOME);
        Transaction expense = new Transaction(2, 1, "Makan", 40L, TransactionType.EXPENSE);
        assertTrue(income.isIncome());
        assertFalse(income.isExpense());
        assertTrue(expense.isExpense());
        assertFalse(expense.isIncome());
        assertEquals(100L, income.signedAmount());
        assertEquals(-40L, expense.signedAmount());
    }

    @Test
    void changeMethodsUpdateFields() {
        Transaction t = new Transaction(1, 1, "Awal", 10L, TransactionType.INCOME);
        t.changeDescription("Baru");
        t.changeAmount(99L);
        t.changeType(TransactionType.EXPENSE);
        t.changeProofPath("proofs/b.png");
        assertEquals("Baru", t.getDescription());
        assertEquals(99L, t.getAmount());
        assertEquals(TransactionType.EXPENSE, t.getType());
        assertEquals("proofs/b.png", t.getProofPath());
    }

    @Test
    void sortOptionsOrderTransactions() {
        Transaction a = new Transaction(1, 1, "A", 300L, TransactionType.INCOME);
        Transaction b = new Transaction(2, 1, "B", 100L, TransactionType.EXPENSE);
        Transaction c = new Transaction(3, 1, "C", 200L, TransactionType.INCOME);

        assertEquals(List.of(2, 3, 1), ids(sorted(SortOption.AMOUNT_ASC, a, b, c)));
        assertEquals(List.of(1, 3, 2), ids(sorted(SortOption.AMOUNT_DESC, a, b, c)));
        assertEquals(List.of(1, 3, 2), ids(sorted(SortOption.INCOME_FIRST, a, b, c)));
        assertEquals(List.of(2, 1, 3), ids(sorted(SortOption.EXPENSE_FIRST, a, b, c)));
        assertEquals(6, SortOption.values().length);
    }

    @Test
    void newestAndOldestFirstOrderByCreatedAt() {
        Transaction a = new Transaction(1, 1, "A", 1L, TransactionType.INCOME, null,
                java.time.LocalDateTime.of(2026, 1, 1, 8, 0));
        Transaction b = new Transaction(2, 1, "B", 1L, TransactionType.INCOME, null,
                java.time.LocalDateTime.of(2026, 1, 3, 8, 0));
        Transaction c = new Transaction(3, 1, "C", 1L, TransactionType.INCOME, null,
                java.time.LocalDateTime.of(2026, 1, 2, 8, 0));
        Transaction d = new Transaction(4, 1, "D", 1L, TransactionType.INCOME, null,
                java.time.LocalDateTime.of(2026, 1, 2, 8, 0));

        assertEquals(List.of(2, 4, 3, 1), ids(sorted(SortOption.NEWEST_FIRST, a, b, c, d)));
        assertEquals(List.of(1, 3, 4, 2), ids(sorted(SortOption.OLDEST_FIRST, a, b, c, d)));
        assertEquals("Terbaru dulu", SortOption.NEWEST_FIRST.label());
        assertEquals("Terlama dulu", SortOption.OLDEST_FIRST.label());
    }

    private static List<Transaction> sorted(SortOption option, Transaction... items) {
        List<Transaction> list = new ArrayList<>(List.of(items));
        list.sort(option.comparator());
        return list;
    }

    private static List<Integer> ids(List<Transaction> list) {
        return list.stream().map(Transaction::getId).toList();
    }
}