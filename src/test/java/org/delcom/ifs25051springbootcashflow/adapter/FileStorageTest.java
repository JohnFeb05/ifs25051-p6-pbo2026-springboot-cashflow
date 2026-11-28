package org.delcom.ifs25051springbootcashflow.adapter;

import org.delcom.ifs25051springbootcashflow.adapter.storage.FileStorage;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStorageTest {

    @Test
    void storeWritesFileUnderFolderWithUuidNameAndLowercaseExtension() throws Exception {
        Path root = Files.createTempDirectory("cashflow-upload-test");
        FileStorage storage = new FileStorage(root.toString());
        String relative = storage.store("proofs", "Struk.PNG", new ByteArrayInputStream(new byte[]{1, 2, 3}));
        assertTrue(relative.startsWith("proofs/"));
        assertTrue(relative.endsWith(".png"));
        Path stored = storage.resolve(relative);
        assertTrue(Files.isRegularFile(stored));
        assertEquals(3L, Files.size(stored));
        assertEquals(root.toAbsolutePath().normalize(), storage.root());
    }

    @Test
    void storeFallsBackToBinExtension() throws Exception {
        Path root = Files.createTempDirectory("cashflow-upload-test");
        FileStorage storage = new FileStorage(root.toString());
        assertTrue(storage.store("proofs", "tanpa-ekstensi", new ByteArrayInputStream(new byte[0])).endsWith(".bin"));
        assertTrue(storage.store("proofs", null, new ByteArrayInputStream(new byte[0])).endsWith(".bin"));
        assertTrue(storage.store("proofs", "a.terlalupanjangekstensi",
                new ByteArrayInputStream(new byte[0])).endsWith(".bin"));
    }

    @Test
    void resolveRejectsPathOutsideRootAndUnsafeExtensionIsReplaced() throws Exception {
        Path root = Files.createTempDirectory("cashflow-upload-test");
        FileStorage storage = new FileStorage(root.toString());
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("../rahasia.txt"));
        String relative = storage.store("proofs", "x./../../evil", new ByteArrayInputStream(new byte[0]));
        assertTrue(relative.endsWith(".bin"));
        assertTrue(storage.resolve(relative).startsWith(root.toAbsolutePath().normalize()));
    }
}
