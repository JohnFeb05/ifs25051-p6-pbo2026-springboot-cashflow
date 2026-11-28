package org.delcom.ifs25051springbootcashflow.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashProducesKnownSha256HexDigest() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                PasswordHasher.hash("abc"));
    }

    @Test
    void matchesComparesRawPasswordWithHash() {
        String hash = PasswordHasher.hash("rahasia");
        assertTrue(PasswordHasher.matches("rahasia", hash));
        assertFalse(PasswordHasher.matches("salah", hash));
    }

    @Test
    void messageDigestRejectsUnknownAlgorithm() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> PasswordHasher.messageDigest("TIDAK-ADA"));
        assertTrue(ex.getMessage().contains("TIDAK-ADA"));
    }
}
