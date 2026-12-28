package app.keystore;

import app.config.AppConfig;
import app.config.Env;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class KekManagerTests {
    private final Path noFolder_path = Paths.get("src/test/resources/keystore/keymanager/.env1");
    private AppConfig noFolderConfig;
    private KekManager kekManager_noFolder;

    private final Path existingKeys_path = Paths.get("src/test/resources/keystore/keymanager/.env2");
    private AppConfig existingKeysConfig;
    private KekManager kekManager_existingKeys;

    @BeforeEach
    void setupConfigs() throws IOException {
        noFolderConfig = AppConfig.fromEnv(new Env(noFolder_path, null));

        existingKeysConfig = AppConfig.fromEnv(new Env(existingKeys_path, null));
    }

    @Test
    void stateCheck_noFolder() {
        Assertions.assertDoesNotThrow(
                () -> kekManager_noFolder = new KekManager(
                        new FileKekStorage(noFolderConfig.getKeysDirectory()),
                        new Manifest(noFolderConfig.getManifestPath())
                        )
        );

        Assertions.assertNotNull(kekManager_noFolder.get(0));
        Assertions.assertNull(kekManager_noFolder.get(1));
    }

    @Test
    void kekCreation_noFolder() {
        Assertions.assertDoesNotThrow(
                () -> kekManager_noFolder = new KekManager(
                        new FileKekStorage(noFolderConfig.getKeysDirectory()),
                        new Manifest(noFolderConfig.getManifestPath())
                )
        );

        Assertions.assertNotNull(kekManager_noFolder.get(0));
        Assertions.assertNull(kekManager_noFolder.get(1));

        Assertions.assertDoesNotThrow(() -> kekManager_noFolder.createNewKek());

        Assertions.assertNotNull(kekManager_noFolder.get(1));
    }

    @Test
    void stateCheck_existingKeys() {
        Assertions.assertDoesNotThrow(
                () -> kekManager_existingKeys = new KekManager(
                        new FileKekStorage(existingKeysConfig.getKeysDirectory()),
                        new Manifest(existingKeysConfig.getManifestPath())
                )
        );

        Assertions.assertNotNull(kekManager_existingKeys.get(0));
        Assertions.assertNotNull(kekManager_existingKeys.get(2));
        Assertions.assertNotNull(kekManager_existingKeys.get(10));
    }

    @Test
    void newestVersion_existingKeys() {
        int existingKeys_initNewestVersion = 10;
        Assertions.assertDoesNotThrow(
                () -> kekManager_existingKeys = new KekManager(
                        new FileKekStorage(existingKeysConfig.getKeysDirectory()),
                        new Manifest(existingKeysConfig.getManifestPath())
                )
        );

        Assertions.assertEquals(
                existingKeys_initNewestVersion,
                kekManager_existingKeys.getNewest().getVersion()
        );
    }

    @Test
    void kekCreation_existingKeys() {
        int existingKeys_initNewestVersion = 10;
        Assertions.assertDoesNotThrow(
                () -> kekManager_existingKeys = new KekManager(
                        new FileKekStorage(existingKeysConfig.getKeysDirectory()),
                        new Manifest(existingKeysConfig.getManifestPath())
                )
        );

        Assertions.assertDoesNotThrow(
                () -> kekManager_existingKeys.createNewKek()
        );

        Assertions.assertEquals(
                existingKeys_initNewestVersion+1,
                kekManager_existingKeys.getNewest().getVersion()
        );
    }

    @AfterEach
    void cleanup_newKeys() throws IOException {
        Path newKeys_dir = noFolderConfig.getKeysDirectory();
        Path keys_dir = existingKeysConfig.getKeysDirectory();

        if (Files.isDirectory(newKeys_dir)) {
            Path kekv0_path = newKeys_dir.resolve("kek-v0.bin");
            Path kekv1_path = newKeys_dir.resolve("kek-v1.bin");

            Files.deleteIfExists(kekv0_path);
            Files.deleteIfExists(kekv1_path);

            Files.delete(newKeys_dir);
        }

        if (Files.isDirectory(keys_dir)) {
            Path kekv1_path = keys_dir.resolve("kek-v1.bin");
            Path kekv11_path = keys_dir.resolve("kek-v11.bin");

            Files.deleteIfExists(kekv1_path);
            Files.deleteIfExists(kekv11_path);
        }

        Files.deleteIfExists(noFolderConfig.getManifestPath());
        Files.deleteIfExists(existingKeysConfig.getManifestPath());
        Files.write(existingKeysConfig.getManifestPath(), List.of("0", "2", "10"));
    }
}
