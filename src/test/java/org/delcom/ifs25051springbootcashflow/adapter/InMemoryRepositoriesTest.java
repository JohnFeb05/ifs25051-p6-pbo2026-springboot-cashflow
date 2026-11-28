package org.delcom.ifs25051springbootcashflow.adapter;

import org.delcom.ifs25051springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25051springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25051springbootcashflow.domain.entity.Role;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.entity.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoriesTest {

    @Test
    void transactionRepositoryGeneratesIdsAndFiltersByUser() {
        TransactionRepository repo = new TransactionRepository();
        Transaction a = repo.save(1, "Gaji", 100L, TransactionType.INCOME);
        Transaction b = repo.save(2, "Makan", 20L, TransactionType.EXPENSE);
        Transaction c = repo.save(1, "Bensin", 30L, TransactionType.EXPENSE);
        assertEquals(1, a.getId());
        assertEquals(2, b.getId());
        assertEquals(3, c.getId());
        assertEquals(List.of(a, c), repo.findByUserId(1));
        assertEquals(3, repo.findAll().size());
        assertEquals(List.of(b), repo.findBy(t -> t.getAmount() == 20L));
    }

    @Test
    void genericOperationsFindDeleteAndUpdate() {
        TransactionRepository repo = new TransactionRepository();
        Transaction a = repo.save(1, "Gaji", 100L, TransactionType.INCOME);
        assertTrue(repo.findById(a.getId()).isPresent());
        assertFalse(repo.findById(99).isPresent());
        a.changeAmount(150L);
        repo.update(a);
        assertEquals(150L, repo.findById(a.getId()).orElseThrow().getAmount());
        assertTrue(repo.deleteById(a.getId()));
        assertFalse(repo.deleteById(a.getId()));
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void findAllReturnsDefensiveCopy() {
        TransactionRepository repo = new TransactionRepository();
        repo.save(1, "Gaji", 100L, TransactionType.INCOME);
        repo.findAll().clear();
        assertEquals(1, repo.findAll().size());
    }

    @Test
    void userRepositoryFindsByUsernameIgnoringCase() {
        UserRepository repo = new UserRepository();
        User user = repo.saveNew("Budi", "hash", "Budi S", Role.USER);
        assertEquals(1, user.getId());
        assertEquals(user, repo.findByUsername("budi").orElseThrow());
        assertFalse(repo.findByUsername("andi").isPresent());
        user.changeFullName("Budi Baru");
        repo.update(user);
        assertEquals("Budi Baru", repo.findById(1).orElseThrow().getFullName());
    }
}
