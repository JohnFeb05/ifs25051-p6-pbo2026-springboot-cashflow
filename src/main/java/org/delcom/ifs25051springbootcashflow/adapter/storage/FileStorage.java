package org.delcom.ifs25051springbootcashflow.adapter.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

/**
 * Menyimpan file upload (foto profil / bukti transaksi) ke folder lokal.
 */
public class FileStorage {
    private final Path root;

    public FileStorage(String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public String store(String folder, String originalFilename, InputStream content) throws IOException {
        Path directory = root.resolve(folder);
        Files.createDirectories(directory);

        String extension = extensionOf(originalFilename);
        String filename = UUID.randomUUID() + extension;
        Path target = directory.resolve(filename);
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return folder + "/" + filename;
    }

    public Path resolve(String relativePath) {
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Path berada di luar folder upload");
        }
        return resolved;
    }

    private static String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return ".bin";
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (!ext.matches("\\.[a-z0-9]{1,9}")) {
            return ".bin";
        }
        return ext;
    }
}