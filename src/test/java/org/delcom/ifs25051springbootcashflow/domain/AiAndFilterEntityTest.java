package org.delcom.ifs25051springbootcashflow.domain;

import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionTypeFilter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiAndFilterEntityTest {

    @Test
    void aiGeneratedTransactionValidity() {
        assertTrue(new AiGeneratedTransaction("Gaji", 100L, TransactionType.INCOME).isValid());
        assertFalse(new AiGeneratedTransaction(null, 100L, TransactionType.INCOME).isValid());
        assertFalse(new AiGeneratedTransaction("  ", 100L, TransactionType.INCOME).isValid());
        assertFalse(new AiGeneratedTransaction("Gaji", 0L, TransactionType.INCOME).isValid());
        assertFalse(new AiGeneratedTransaction("Gaji", 100L, null).isValid());
    }

    @Test
    void typeFilterMatchesAndLabels() {
        Transaction income = new Transaction(1, 1, "Gaji", 100L, TransactionType.INCOME);
        Transaction expense = new Transaction(2, 1, "Makan", 50L, TransactionType.EXPENSE);
        assertTrue(TransactionTypeFilter.ALL.matches(income));
        assertTrue(TransactionTypeFilter.ALL.matches(expense));
        assertTrue(TransactionTypeFilter.INCOME.matches(income));
        assertFalse(TransactionTypeFilter.INCOME.matches(expense));
        assertTrue(TransactionTypeFilter.EXPENSE.matches(expense));
        assertFalse(TransactionTypeFilter.EXPENSE.matches(income));
        assertEquals("Semua jenis", TransactionTypeFilter.ALL.label());
        assertEquals("Pemasukan", TransactionTypeFilter.INCOME.label());
        assertEquals("Pengeluaran", TransactionTypeFilter.EXPENSE.label());
    }
}
