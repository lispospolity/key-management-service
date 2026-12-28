package app.keystore;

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

public class KekManagerTests {
    KekManager buildKekManager(Path mainDir) throws IOException {
        Path keysDirectoryPath = mainDir.resolve("keys");
        Path manifestPath = mainDir.resolve("manifest");

        KekStorage storage = new KekStorage(keysDirectoryPath);
        Manifest manifest = new Manifest(manifestPath);

        return new KekManager(storage, manifest);
    }

    void fillDirectory(Path mainDir) throws IOException, NoSuchAlgorithmException {
        Path keysDirectory = mainDir.resolve("keys");
        Files.createDirectories(keysDirectory);

        Key key0 = KeyGenerator.getInstance("AES").generateKey();
        Key key2 = KeyGenerator.getInstance("AES").generateKey();
        Key key10 = KeyGenerator.getInstance("AES").generateKey();

        Path key0Path = keysDirectory.resolve("kek-v0.bin");
        Path key2Path = keysDirectory.resolve("kek-v2.bin");
        Path key10Path = keysDirectory.resolve("kek-v10.bin");

        Files.write(key0Path, key0.getEncoded());
        Files.write(key2Path, key2.getEncoded());
        Files.write(key10Path, key10.getEncoded());

        Path manifestPath = mainDir.resolve("manifest");
        Files.write(manifestPath, List.of("0", "2", "10"));
    }



    @Test
    void stateCheck_noFolder(@TempDir Path tempDir) throws IOException {
        KekManager kekManager = buildKekManager(tempDir.resolve("kms-data"));

        Assertions.assertNotNull(kekManager.get(0));
        Assertions.assertNull(kekManager.get(1));
    }

    @Test
    void kekCreation_noFolder(@TempDir Path tempDir) throws IOException {
        KekManager kekManager = buildKekManager(tempDir.resolve("kms-data"));

        Assertions.assertNotNull(kekManager.get(0));
        Assertions.assertNull(kekManager.get(1));

        Assertions.assertDoesNotThrow(kekManager::createNewKek);

        Assertions.assertNotNull(kekManager.get(1));
    }

    @Test
    void stateCheck_existingKeys(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        fillDirectory(tempDir);
        KekManager kekManager = buildKekManager(tempDir);

        Assertions.assertNotNull(kekManager.get(0));
        Assertions.assertNotNull(kekManager.get(2));
        Assertions.assertNotNull(kekManager.get(10));
    }

    @Test
    void newestVersion_existingKeys(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        int existingKeys_initNewestVersion = 10;
        fillDirectory(tempDir);
        KekManager kekManager = buildKekManager(tempDir);

        Assertions.assertEquals(
                existingKeys_initNewestVersion,
                kekManager.getNewest().getVersion()
        );
    }

    @Test
    void kekCreation_existingKeys(@TempDir Path tempDir) throws IOException, NoSuchAlgorithmException {
        int existingKeys_initNewestVersion = 10;
        fillDirectory(tempDir);
        KekManager kekManager = buildKekManager(tempDir);

        Assertions.assertDoesNotThrow(kekManager::createNewKek);

        Assertions.assertEquals(
                existingKeys_initNewestVersion + 1,
                kekManager.getNewest().getVersion()
        );
    }
}
