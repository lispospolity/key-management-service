package app.keystore;

import app.key.EnvelopeGenerator;
import app.key.Kek;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

public class KekManagerTests {
    KekManager buildKekManager(Path mainDir) throws IOException, GeneralSecurityException {
        Path keysDirectoryPath = mainDir.resolve("keys");
        Path manifestPath = mainDir.resolve("manifest");

        KekStorage storage = new KekStorage(keysDirectoryPath);
        Manifest manifest = new Manifest(manifestPath);

        return new KekManager(storage, manifest);
    }

    void fillDirectory(Path mainDir) throws IOException, GeneralSecurityException {
        Path keysDirectory = mainDir.resolve("keys");
        Files.createDirectories(keysDirectory);

        KekStorage kekStorage = new KekStorage(keysDirectory);
        Manifest manifest = new Manifest(mainDir.resolve("manifest"));

        Kek kek = new Kek(0);
        kekStorage.saveKey(kek);
        manifest.addVersion(kek.getVersion(), EnvelopeGenerator.generate(kek));

        kek = new Kek(2);
        kekStorage.saveKey(kek);
        manifest.addVersion(kek.getVersion(), EnvelopeGenerator.generate(kek));

        kek = new Kek(10);
        kekStorage.saveKey(kek);
        manifest.addVersion(kek.getVersion(), EnvelopeGenerator.generate(kek));
    }



    @Test
    void stateCheck_noFolder(@TempDir Path tempDir) throws IOException, GeneralSecurityException {
        KekManager kekManager = buildKekManager(tempDir.resolve("kms-data"));

        Assertions.assertNotNull(kekManager.get(0));
        Assertions.assertNull(kekManager.get(1));
    }

    @Test
    void kekCreation_noFolder(@TempDir Path tempDir) throws IOException, GeneralSecurityException {
        KekManager kekManager = buildKekManager(tempDir.resolve("kms-data"));

        Assertions.assertNotNull(kekManager.get(0));
        Assertions.assertNull(kekManager.get(1));

        Assertions.assertDoesNotThrow(kekManager::createNewKek);

        Assertions.assertNotNull(kekManager.get(1));
    }

    @Test
    void stateCheck_existingKeys(@TempDir Path tempDir) throws IOException, GeneralSecurityException {
        fillDirectory(tempDir);
        KekManager kekManager = buildKekManager(tempDir);

        Assertions.assertNotNull(kekManager.get(0));
        Assertions.assertNotNull(kekManager.get(2));
        Assertions.assertNotNull(kekManager.get(10));
    }

    @Test
    void newestVersion_existingKeys(@TempDir Path tempDir) throws IOException, GeneralSecurityException {
        int existingKeys_initNewestVersion = 10;
        fillDirectory(tempDir);
        KekManager kekManager = buildKekManager(tempDir);

        Assertions.assertEquals(
                existingKeys_initNewestVersion,
                kekManager.getNewest().getVersion()
        );
    }

    @Test
    void kekCreation_existingKeys(@TempDir Path tempDir) throws IOException, GeneralSecurityException {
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
