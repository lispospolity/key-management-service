package app.keystore;

import app.key.Kek;
import app.keystore.dto.KekIntegrityReport;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.KeyGenerator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

public class KekStoreTests {
    @Test
    void nonexistentPath(@TempDir Path tempDir) throws IOException {
        FileKekStorage kekStorage = new FileKekStorage(tempDir.resolve("empty"));

        Assertions.assertTrue(kekStorage.getAll().isEmpty());
    }

    @Test
    void nonexistentPath_save(@TempDir Path tempDir) throws IOException {
        FileKekStorage kekStorage = new FileKekStorage(tempDir.resolve("empty"));

        kekStorage.saveKey(new Kek(0));

        Assertions.assertFalse(kekStorage.getAll().isEmpty());

        kekStorage.saveKey(new Kek(1));

        Map<Integer, Kek> keys = kekStorage.getAll();

        Assertions.assertNotNull(keys.get(0));
        Assertions.assertNotNull(keys.get(1));
    }

    void prepareExistingDir(Path dir) throws IOException, NoSuchAlgorithmException {
        Files.createDirectories(dir);

        Key key = KeyGenerator.getInstance("AES").generateKey();

        Files.write(dir.resolve("kek-v.bin"), key.getEncoded());
        Files.write(dir.resolve("kek-v0.bin"), key.getEncoded());
        Files.write(dir.resolve("kekv0.bin"), key.getEncoded());
        Files.write(dir.resolve("key-v0.bin"), key.getEncoded());
    }

    @Test
    void existingPath(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        prepareExistingDir(tempDir);

        FileKekStorage kekStorage = new FileKekStorage(tempDir);
        Map<Integer, Kek> keys = kekStorage.getAll();

        Kek kek = keys.get(0);
        Assertions.assertNotNull(kek);

        Assertions.assertEquals(0, kek.getVersion());
    }

    @Test
    void existingPath_save(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        prepareExistingDir(tempDir);

        FileKekStorage kekStorage = new FileKekStorage(tempDir);

        kekStorage.saveKey(new Kek(1));

        Map<Integer, Kek> keys = kekStorage.getAll();

        Assertions.assertEquals(2, keys.size());

        Assertions.assertNotNull(keys.get(1));
    }

    @Test
    void occupiedPath(@TempDir Path tempDir) throws IOException {
        Path tempFile = tempDir.resolve("file.tmp");
        Files.createFile(tempFile);

        FileKekStorage kekStorage = new FileKekStorage(tempFile);
        Assertions.assertThrows(
                IOException.class,
                kekStorage::getAll);
    }

    @Test
    void checkIntegrity_incorrectValue(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        prepareExistingDir(tempDir);

        FileKekStorage kekStorage = new FileKekStorage(tempDir);

        Kek kek = new Kek(0);

        KekIntegrityReport report = kekStorage.checkKeyIntegrity(kek);

        Assertions.assertFalse(report.isValid());
    }

    @Test
    void checkIntegrity_nonexistentFile(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        prepareExistingDir(tempDir);

        FileKekStorage kekStorage = new FileKekStorage(tempDir);

        Kek kek = new Kek(100);

        KekIntegrityReport report = kekStorage.checkKeyIntegrity(kek);

        Assertions.assertFalse(report.isValid());
    }

    @Test
    void checkIntegrity_success(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        prepareExistingDir(tempDir);

        FileKekStorage kekStorage = new FileKekStorage(tempDir);

        Kek kek = new Kek(1);

        kekStorage.saveKey(kek);

        KekIntegrityReport report = kekStorage.checkKeyIntegrity(kek);

        Assertions.assertTrue(report.isValid());
    }
}
