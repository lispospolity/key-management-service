package app.key;

import app.config.AppConfig;
import app.dto.Result;
import app.dto.response.ErrorResponse;
import app.key.dto.RewrapServiceResponse;
import app.key.dto.UnwrapServiceResponse;
import app.key.dto.WrapServiceResponse;
import app.keystore.KekStorage;
import app.keystore.KekManager;
import app.keystore.Manifest;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.UUID;

public class KeyServiceTests {
    private Dek unwrapped0;
    private Envelope wrapped0;

    private Envelope wrapped10;

    private KeyService keyService;

    void fillDirectory(Path mainDir) throws IOException, GeneralSecurityException {
        Path keysDirectoryPath = mainDir.resolve("keys");
        Path manifestPath = mainDir.resolve("manifest");
        Files.createDirectories(keysDirectoryPath);

        Kek kek0 = new Kek(0);
        Kek kek10 = new Kek(10);

        KekStorage kekStorage = new KekStorage(keysDirectoryPath);
        Manifest manifest = new Manifest(manifestPath);

        kekStorage.saveKey(kek0);
        manifest.addVersion(0, EnvelopeGenerator.generate(kek0));

        kekStorage.saveKey(kek10);
        manifest.addVersion(10, EnvelopeGenerator.generate(kek10));
    }

    @BeforeEach
    void setupKeys(@TempDir Path tempDir) throws GeneralSecurityException, IOException {
        fillDirectory(tempDir);

        AppConfig appConfig = AppConfig.builder()
                .kmsDataDir(tempDir)
                .build();
        KekManager kekManager = new KekManager(
                new KekStorage(appConfig.getKeysDirectory()),
                new Manifest(appConfig.getManifestPath())
        );
        keyService = new KeyService(kekManager);

        Kek kek0 = kekManager.get(0);
        Assertions.assertNotNull(kek0);

        Kek kek10 = kekManager.getNewest();

        Cipher wrapper = Cipher.getInstance("AES/KWP/NoPadding");
        wrapper.init(Cipher.WRAP_MODE, kek0);

        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
        keyGenerator.init(256);

        SecretKey key1 = keyGenerator.generateKey();

        unwrapped0 = new Dek(key1.getEncoded());
        byte[] wrappedBytes0 = wrapper.wrap(key1);
        wrapped0 = new Envelope(Envelope.AES_ALGORITHM, kek0.getVersion(), wrappedBytes0);

        wrapper.init(Cipher.WRAP_MODE, kek10);
        byte[] wrappedBytes10 = wrapper.wrap(key1);
        wrapped10 = new Envelope(Envelope.AES_ALGORITHM, kek10.getVersion(), wrappedBytes10);
    }

    @Test
    void wrap_success() {
        String id = UUID.randomUUID().toString();

        Result result = keyService.wrap(unwrapped0.toBase64(), id);

        Assertions.assertEquals(KeyService.KeyServiceError.SUCCESS, result.error());

        WrapServiceResponse response = Assertions.assertInstanceOf(WrapServiceResponse.class, result.response());

        Envelope envelope = new Envelope(response.wrappedKeyBase64());

        Assertions.assertArrayEquals(wrapped10.getWrapped(), envelope.getWrapped());
    }

    @Test
    void wrap_nullInput() {
        String keyId = UUID.randomUUID().toString();
        Result result = keyService.wrap(null, keyId);

        Assertions.assertEquals(KeyService.KeyServiceError.INVALID_KEY, result.error());

        Assertions.assertInstanceOf(ErrorResponse.class, result.response());
    }

    @Test
    void unwrap_success() {
        String keyId = UUID.randomUUID().toString();

        Result result = keyService.unwrap(wrapped0.toBase64(), keyId);

        Assertions.assertEquals(KeyService.KeyServiceError.SUCCESS, result.error());

        UnwrapServiceResponse response = Assertions.assertInstanceOf(UnwrapServiceResponse.class, result.response());

        Dek unwrappedKey = new Dek(response.unwrappedKeyBase64());
        Assertions.assertArrayEquals(unwrapped0.getEncoded(), unwrappedKey.getEncoded());
    }

    @Test
    void unwrap_nullInput() {
        String keyId = UUID.randomUUID().toString();
        Result result = keyService.unwrap(null, keyId);

        Assertions.assertEquals(KeyService.KeyServiceError.INVALID_ENVELOPE, result.error());

        Assertions.assertInstanceOf(ErrorResponse.class, result.response());
    }

    @Test
    void rewrap_holeTest() {
        String keyId = UUID.randomUUID().toString();
        Result result = keyService.rewrap(wrapped0.toBase64(), keyId);

        Assertions.assertEquals(KeyService.KeyServiceError.SUCCESS, result.error());

        RewrapServiceResponse response = Assertions.assertInstanceOf(RewrapServiceResponse.class, result.response());

        Assertions.assertNotEquals(wrapped0.toBase64(), response.wrappedKeyBase64());
        Envelope respEnvelope = new Envelope(response.wrappedKeyBase64());

        Assertions.assertNotEquals(wrapped0.getKekVersion(), respEnvelope.getKekVersion());
        Assertions.assertEquals(10, respEnvelope.getKekVersion());

        Assertions.assertFalse(Arrays.equals(wrapped0.getWrapped(), respEnvelope.getWrapped()));

        Assertions.assertArrayEquals(wrapped10.getWrapped(), respEnvelope.getWrapped());
    }

    @AfterAll
    static void cleanupDebugLog() throws IOException {
        Path path = Path.of("debug.log");

        Assertions.assertTrue(Files.exists(path));
        Files.deleteIfExists(path);
    }
}
