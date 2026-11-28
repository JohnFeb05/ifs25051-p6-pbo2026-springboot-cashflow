package org.delcom.ifs25051springbootcashflow.usecase;

import org.delcom.ifs25051springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25051springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25051springbootcashflow.domain.entity.Role;
import org.delcom.ifs25051springbootcashflow.domain.entity.User;
import org.delcom.ifs25051springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthAndUserUseCaseTest {

    private AuthUseCase auth;
    private UserUseCase users;

    @BeforeEach
    void setUp() {
        UserRepository repository = new UserRepository();
        auth = new AuthUseCase(repository);
        users = new UserUseCase(repository);
    }

    @Test
    void registerHashesPasswordAndAssignsUserRole() throws Exception {
        User user = auth.register("  budi  ", "rahasia", "  Budi Santoso ");
        assertEquals("budi", user.getUsername());
        assertEquals("Budi Santoso", user.getFullName());
        assertEquals(Role.USER, user.getRole());
        assertFalse(user.isAdmin());
        assertTrue(PasswordHasher.matches("rahasia", user.getPasswordHash()));
        assertFalse("rahasia".equals(user.getPasswordHash()));
    }

    @Test
    void registerValidatesInputAndRejectsDuplicateUsername() throws Exception {
        assertThrows(ValidationException.class, () -> auth.register(" ", "rahasia", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register(null, "rahasia", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi", "abc", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi", null, "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi", "rahasia", " "));
        assertThrows(ValidationException.class, () -> auth.register("budi", "rahasia", null));
        auth.register("budi", "rahasia", "Budi");
        assertThrows(ValidationException.class, () -> auth.register("BUDI", "rahasia", "Budi 2"));
    }

    @Test
    void loginSucceedsWithCorrectCredentialsOnly() throws Exception {
        User registered = auth.register("budi", "rahasia", "Budi");
        assertSame(registered, auth.login("budi", "rahasia"));
        assertThrows(ValidationException.class, () -> auth.login("budi", "salah"));
        assertThrows(ValidationException.class, () -> auth.login("tidak-ada", "rahasia"));
        assertThrows(ValidationException.class, () -> auth.login(" ", "rahasia"));
        assertThrows(ValidationException.class, () -> auth.login(null, "rahasia"));
        assertThrows(ValidationException.class, () -> auth.login("budi", ""));
        assertThrows(ValidationException.class, () -> auth.login("budi", null));
    }

    @Test
    void ensureRootAdminCreatesOnceAndValidates() throws Exception {
        User first = auth.ensureRootAdmin("admin", "admin");
        User second = auth.ensureRootAdmin("admin", "ganti");
        assertTrue(first.isAdmin());
        assertSame(first, second);
        assertEquals(1, users.listUsers().size());
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(null, "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("admin", ""));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("admin", null));
    }

    @Test
    void updateProfileChangesNameAndOptionalPassword() throws Exception {
        User user = auth.register("budi", "rahasia", "Budi");
        users.updateProfile(user.getId(), " Budi Baru ", null);
        assertEquals("Budi Baru", users.getUser(user.getId()).getFullName());
        assertTrue(PasswordHasher.matches("rahasia", user.getPasswordHash()));

        users.updateProfile(user.getId(), "Budi Baru", "   ");
        assertTrue(PasswordHasher.matches("rahasia", user.getPasswordHash()));

        users.updateProfile(user.getId(), "Budi Baru", "passwordbaru");
        assertTrue(PasswordHasher.matches("passwordbaru", user.getPasswordHash()));
    }

    @Test
    void updateProfileValidates() throws Exception {
        User user = auth.register("budi", "rahasia", "Budi");
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), " ", null));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), null, null));
        assertThrows(ValidationException.class, () -> users.updateProfile(user.getId(), "Budi", "abc"));
        assertThrows(EntityNotFoundException.class, () -> users.updateProfile(404, "Budi", null));
    }

    @Test
    void updatePhotoValidatesAndStoresPath() throws Exception {
        User user = auth.register("budi", "rahasia", "Budi");
        users.updatePhoto(user.getId(), "profiles/a.png");
        assertEquals("profiles/a.png", users.getUser(user.getId()).getPhotoPath());
        assertThrows(ValidationException.class, () -> users.updatePhoto(user.getId(), " "));
        assertThrows(ValidationException.class, () -> users.updatePhoto(user.getId(), null));
        assertThrows(EntityNotFoundException.class, () -> users.updatePhoto(404, "profiles/a.png"));
        assertThrows(EntityNotFoundException.class, () -> users.getUser(404));
    }
}
