package app.backup.local;

import app.backup.BackupStorage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.KeyGenerator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.stream.Stream;

public class LocalBackupStorageTests {
    void fillDirectory(Path directory) throws IOException, NoSuchAlgorithmException {
        Path keysDirectory = directory.resolve("keys");

        Files.createDirectories(keysDirectory);

        for (int i = 0; i < 100; i++) {
            Key key = KeyGenerator.getInstance("AES").generateKey();
            Path keyPath = keysDirectory.resolve("key"+i+".bin");

            Files.createFile(keyPath);

            Files.write(
                    keyPath,
                    key.getEncoded()
            );
        }

        Path manifest = directory.resolve("manifest");

        Files.write(manifest, List.of("a", "b", "c"));
    }

    Path getFirstDirectory(Path parentDirectory) throws IOException {
        try (Stream<Path> paths = Files.list(parentDirectory)) {
            return paths
                    .filter(Files::isDirectory)
                    .findFirst()
                    .orElseThrow(() -> new IOException("Directory not found."));
        }
    }

    @Test
    void save_success(@TempDir Path source, @TempDir Path target) throws IOException, NoSuchAlgorithmException {
        fillDirectory(source);
        BackupStorage backupStorage = new LocalBackupStorage(source, target);

        backupStorage.save();
        Path backupPath = getFirstDirectory(target);

        Assertions.assertTrue(
                LocalDirectoryHelper.directoriesMatch(source, backupPath)
        );
    }

    @Test
    void pull_success(@TempDir Path mainScope) throws IOException, NoSuchAlgorithmException {
        Path source = mainScope.resolve("kms-data");
        Path target = mainScope.resolve("backups");

        fillDirectory(source);
        fillDirectory(target.resolve("kms-backup-1111"));
        BackupStorage backupStorage = new LocalBackupStorage(source, target);

        backupStorage.pull();
        Path backupPath = getFirstDirectory(target);

        Assertions.assertTrue(
                LocalDirectoryHelper.directoriesMatch(backupPath, source)
        );

        Path newKmsDir = mainScope.resolve("kms-data-faulty");

        Assertions.assertTrue(
                Files.isDirectory(newKmsDir)
        );

        Assertions.assertFalse(
                LocalDirectoryHelper.directoriesMatch(source, newKmsDir)
        );
    }
}
