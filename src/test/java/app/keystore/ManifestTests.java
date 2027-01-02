package app.keystore;

import app.key.Envelope;
import app.key.EnvelopeGenerator;
import app.key.Kek;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.Cipher;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

public class ManifestTests {
    private Path manifestOneKey;
    private Path manifestThreeKeys;

    private Kek one_kek;

    private Kek three_kek0;
    private Kek three_kek1;
    private Kek three_kek5;

    @BeforeEach
    void createManifests(@TempDir Path directory1, @TempDir Path directory2) throws IOException, GeneralSecurityException {
        Path manifestOne = directory1.resolve("manifest");
        fillManifestOneKey(manifestOne);
        manifestOneKey = manifestOne;

        Path manifestTwo = directory2.resolve("manifest");
        fillManifestThreeKeys(manifestTwo);
        manifestThreeKeys = manifestTwo;
    }
    void fillManifestOneKey(Path manifestPath) throws IOException, GeneralSecurityException {
        one_kek = new Kek(0);
        Envelope envelope = EnvelopeGenerator.generate(one_kek);

        Files.write(
                manifestPath,
                List.of(
                        "formatVersion=1",
                        "0: " + envelope.toBase64()
                )
        );
    }
    void fillManifestThreeKeys(Path manifestPath) throws GeneralSecurityException, IOException {
        three_kek0 = new Kek(0);
        Envelope envelope0 = EnvelopeGenerator.generate(three_kek0);

        three_kek1 = new Kek(1);
        Envelope envelope1 = EnvelopeGenerator.generate(three_kek1);

        three_kek5 = new Kek(5);
        Envelope envelope5 = EnvelopeGenerator.generate(three_kek5);

        Files.write(
                manifestPath,
                List.of(
                        "formatVersion=1",
                        "0: " + envelope0.toBase64(),
                        "1: " + envelope1.toBase64(),
                        "5: " + envelope5.toBase64()
                )
        );
    }

    @Test
    void constructor_shouldCreateNewManifest(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        new Manifest(manifestPath);

        Assertions.assertTrue(Files.isRegularFile(manifestPath));
    }

    @Test
    void constructor_shouldRejectExperimentalFormat(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        List<String> lines = List.of("0", "1", "2", "3", "4");

        Files.write(manifestPath, lines);

        Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Manifest(manifestPath)
        );
    }

    @Test
    void constructor_shouldReadOneKekVersion() throws IOException {
        Manifest manifest = new Manifest(manifestOneKey);

        Assertions.assertEquals(1, manifest.getRegisteredVersions().size());
    }

    @Test
    void constructor_shouldReadThreeKekVersions() throws IOException {
        Manifest manifest = new Manifest(manifestThreeKeys);

        Assertions.assertEquals(3, manifest.getRegisteredVersions().size());
    }

    @Test
    void shouldProvideUnwrappableDeks() throws IOException, GeneralSecurityException {
        Manifest manifest = new Manifest(manifestThreeKeys);

        Cipher cipher = Cipher.getInstance("AES/KWP/NoPadding");
        cipher.init(Cipher.UNWRAP_MODE, three_kek0);

        Envelope envelope0 = manifest.getEnvelopeByKekVersion(0);

        Assertions.assertDoesNotThrow(
                () -> cipher.unwrap(envelope0.getWrapped(), envelope0.getAlgorithm(), Cipher.SECRET_KEY)
        );


        cipher.init(Cipher.UNWRAP_MODE, three_kek1);

        Envelope envelope1 = manifest.getEnvelopeByKekVersion(1);

        Assertions.assertDoesNotThrow(
                () -> cipher.unwrap(envelope1.getWrapped(), envelope1.getAlgorithm(), Cipher.SECRET_KEY)
        );


        cipher.init(Cipher.UNWRAP_MODE, three_kek5);

        Envelope envelope5 = manifest.getEnvelopeByKekVersion(5);

        Assertions.assertDoesNotThrow(
                () -> cipher.unwrap(envelope5.getWrapped(), envelope5.getAlgorithm(), Cipher.SECRET_KEY)
        );
    }
}
