package org.delcom.ifs25051springbootcashflow.adapter;

import org.delcom.ifs25051springbootcashflow.adapter.repository.JdbcTransactionRepository;
import org.delcom.ifs25051springbootcashflow.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25051springbootcashflow.adapter.repository.SchemaInitializer;
import org.delcom.ifs25051springbootcashflow.domain.entity.Role;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.entity.User;
import org.delcom.ifs25051springbootcashflow.support.TestDataSources;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoriesTest {

    private JdbcUserRepository users;
    private JdbcTransactionRepository transactions;
    private User owner;

    @BeforeEach
    void setUp() {
        DataSource dataSource = TestDataSources.h2();
        SchemaInitializer.initialize(dataSource);
        users = new JdbcUserRepository(dataSource);
        transactions = new JdbcTransactionRepository(dataSource);
        owner = users.saveNew("budi", "hash", "Budi", Role.USER);
    }

    @Test
    void schemaInitializerIsIdempotent() {
        DataSource dataSource = TestDataSources.h2();
        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource);
    }

    @Test
    void schemaInitializerReportsConnectionFailure() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> SchemaInitializer.initialize(TestDataSources.broken()));
        assertTrue(ex.getMessage().contains("Gagal menginisialisasi schema database"));
    }

    @Test
    void saveAndFindTransaction() {
        Transaction saved = transactions.save(owner.getId(), "Gaji", 1_000_000L, TransactionType.INCOME);
        assertTrue(saved.getId() > 0);
        Transaction found = transactions.findById(saved.getId()).orElseThrow();
        assertEquals("Gaji", found.getDescription());
        assertEquals(1_000_000L, found.getAmount());
        assertEquals(TransactionType.INCOME, found.getType());
        assertNull(found.getProofPath());
        assertNotNull(found.getCreatedAt());
        assertFalse(transactions.findById(9999).isPresent());
    }

    @Test
    void saveEntityKeepsProofPath() {
        Transaction draft = new Transaction(0, owner.getId(), "Makan", 25_000L, TransactionType.EXPENSE,
                "proofs/a.png", java.time.LocalDateTime.now());
        Transaction saved = transactions.save(draft);
        assertEquals("proofs/a.png", transactions.findById(saved.getId()).orElseThrow().getProofPath());
    }

    @Test
    void findByUserIdFindAllAndFindBy() {
        User other = users.saveNew("andi", "hash", "Andi", Role.USER);
        transactions.save(owner.getId(), "Gaji", 100L, TransactionType.INCOME);
        transactions.save(owner.getId(), "Makan", 20L, TransactionType.EXPENSE);
        transactions.save(other.getId(), "Bonus", 50L, TransactionType.INCOME);
        assertEquals(2, transactions.findByUserId(owner.getId()).size());
        assertEquals(1, transactions.findByUserId(other.getId()).size());
        assertEquals(3, transactions.findAll().size());
        List<Transaction> expenses = transactions.findBy(t -> t.getType() == TransactionType.EXPENSE);
        assertEquals(1, expenses.size());
        assertEquals("Makan", expenses.get(0).getDescription());
    }

    @Test
    void updatePersistsChanges() {
        Transaction saved = transactions.save(owner.getId(), "Gaji", 100L, TransactionType.INCOME);
        saved.changeDescription("Gaji Bulanan");
        saved.changeAmount(250L);
        saved.changeType(TransactionType.EXPENSE);
        saved.changeProofPath("proofs/b.png");
        transactions.update(saved);
        Transaction reloaded = transactions.findById(saved.getId()).orElseThrow();
        assertEquals("Gaji Bulanan", reloaded.getDescription());
        assertEquals(250L, reloaded.getAmount());
        assertEquals(TransactionType.EXPENSE, reloaded.getType());
        assertEquals("proofs/b.png", reloaded.getProofPath());
    }

    @Test
    void deleteReportsWhetherRowExisted() {
        Transaction saved = transactions.save(owner.getId(), "Gaji", 100L, TransactionType.INCOME);
        assertTrue(transactions.deleteById(saved.getId()));
        assertFalse(transactions.deleteById(saved.getId()));
        assertTrue(transactions.findAll().isEmpty());
    }

    @Test
    void foreignKeyRejectsUnknownUser() {
        assertThrows(IllegalStateException.class,
                () -> transactions.save(9999, "Gaji", 100L, TransactionType.INCOME));
    }

    @Test
    void transactionRepositoryWrapsSqlErrors() {
        JdbcTransactionRepository broken = new JdbcTransactionRepository(TestDataSources.broken());
        Transaction t = new Transaction(1, 1, "X", 1L, TransactionType.INCOME);
        assertThrows(IllegalStateException.class, broken::findAll);
        assertThrows(IllegalStateException.class, () -> broken.findByUserId(1));
        assertThrows(IllegalStateException.class, () -> broken.findById(1));
        assertThrows(IllegalStateException.class, () -> broken.save(1, "X", 1L, TransactionType.INCOME));
        assertThrows(IllegalStateException.class, () -> broken.save(t));
        assertThrows(IllegalStateException.class, () -> broken.deleteById(1));
        assertThrows(IllegalStateException.class, () -> broken.update(t));
        assertThrows(IllegalStateException.class, () -> broken.findBy(x -> true));
    }

    @Test
    void userRepositoryCrud() {
        assertEquals("budi", users.findByUsername("BUDI").orElseThrow().getUsername());
        assertFalse(users.findByUsername("tidak-ada").isPresent());
        assertEquals(Role.USER, users.findById(owner.getId()).orElseThrow().getRole());
        users.saveNew("admin", "hash", "Administrator", Role.ADMIN);
        assertEquals(2, users.findAll().size());
        assertEquals(1, users.findBy(User::isAdmin).size());

        owner.changeFullName("Budi Baru");
        owner.changePasswordHash("hash2");
        owner.changePhotoPath("profiles/a.png");
        users.update(owner);
        User reloaded = users.findById(owner.getId()).orElseThrow();
        assertEquals("Budi Baru", reloaded.getFullName());
        assertEquals("hash2", reloaded.getPasswordHash());
        assertEquals("profiles/a.png", reloaded.getPhotoPath());

        User viaSave = users.save(new User(0, "citra", "h", "Citra", Role.USER, null));
        assertTrue(viaSave.getId() > 0);
        assertTrue(users.deleteById(viaSave.getId()));
        assertFalse(users.deleteById(viaSave.getId()));
    }

    @Test
    void userRepositoryRejectsDuplicateUsernameAndWrapsSqlErrors() {
        assertThrows(IllegalStateException.class, () -> users.saveNew("budi", "h", "Budi 2", Role.USER));
        JdbcUserRepository broken = new JdbcUserRepository(TestDataSources.broken());
        User u = new User(1, "x", "h", "X", Role.USER, null);
        assertThrows(IllegalStateException.class, broken::findAll);
        assertThrows(IllegalStateException.class, () -> broken.findById(1));
        assertThrows(IllegalStateException.class, () -> broken.findByUsername("x"));
        assertThrows(IllegalStateException.class, () -> broken.saveNew("x", "h", "X", Role.USER));
        assertThrows(IllegalStateException.class, () -> broken.save(u));
        assertThrows(IllegalStateException.class, () -> broken.deleteById(1));
        assertThrows(IllegalStateException.class, () -> broken.update(u));
    }

    @Test
    void saveFailsWhenDatabaseReturnsNoGeneratedKey() {
        DataSource base = TestDataSources.h2();
        SchemaInitializer.initialize(base);
        User real = new JdbcUserRepository(base).saveNew("citra", "h", "Citra", Role.USER);
        DataSource withoutKeys = TestDataSources.noGeneratedKeys(base);

        JdbcUserRepository brokenUsers = new JdbcUserRepository(withoutKeys);
        assertThrows(IllegalStateException.class, () -> brokenUsers.saveNew("dodi", "h", "Dodi", Role.USER));

        JdbcTransactionRepository brokenTransactions = new JdbcTransactionRepository(withoutKeys);
        assertThrows(IllegalStateException.class,
                () -> brokenTransactions.save(real.getId(), "Gaji", 1L, TransactionType.INCOME));
    }

    @Test
    void userRepositoryIgnoresFailureWhenClosingConnection() {
        DataSource base = TestDataSources.h2();
        SchemaInitializer.initialize(base);
        new JdbcUserRepository(base).saveNew("eka", "h", "Eka", Role.USER);
        JdbcUserRepository users = new JdbcUserRepository(TestDataSources.failingClose(base));
        assertEquals("eka", users.findByUsername("eka").orElseThrow().getUsername());
    }
}
