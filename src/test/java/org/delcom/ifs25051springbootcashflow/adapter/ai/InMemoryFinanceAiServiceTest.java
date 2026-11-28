package org.delcom.ifs25051springbootcashflow.adapter.ai;

import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InMemoryFinanceAiServiceTest {

    @Test
    void defaultStubReturnsIncomeAndExpenseAndRemembersPrompt() {
        InMemoryFinanceAiService service = new InMemoryFinanceAiService();
        assertNull(service.lastPrompt());
        List<AiGeneratedTransaction> result = service.generateTransactions("apa saja");
        assertEquals("apa saja", service.lastPrompt());
        assertEquals(2, result.size());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
    }

    @Test
    void customResultIsReturned() {
        AiGeneratedTransaction item = new AiGeneratedTransaction("Kopi", 15_000L, TransactionType.EXPENSE);
        assertEquals(List.of(item), new InMemoryFinanceAiService(List.of(item)).generateTransactions("x"));
    }
}
