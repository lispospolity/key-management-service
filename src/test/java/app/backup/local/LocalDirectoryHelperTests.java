package app.backup.local;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.KeyGenerator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.util.List;

public class LocalDirectoryHelperTests {

    Path filledDir1;
    Path filledDir2;

    @BeforeEach
    void fillTemporaryDirs(@TempDir Path tempDir1, @TempDir Path tempDir2) throws IOException, NoSuchAlgorithmException {
        fillTwoEqualDirectories(tempDir1, tempDir2);

        filledDir1 = tempDir1;
        filledDir2 = tempDir2;
    }

    void fillTwoEqualDirectories(Path firstDir, Path secondDir) throws IOException, NoSuchAlgorithmException {
        Path manifest1 = firstDir.resolve("manifest");
        Path keys1 = firstDir.resolve("keys");
        Path manifest2 = secondDir.resolve("manifest");
        Path keys2 = secondDir.resolve("keys");

        Files.createFile(manifest1);
        Files.write(manifest1, List.of("a", "b", "c"));
        Files.createFile(manifest2);
        Files.write(manifest2, List.of("a", "b", "c"));

        Files.createDirectories(keys1);
        Files.createDirectories(keys2);

        for (int j = 0; j < 100; j++) {
            Key key = KeyGenerator.getInstance("AES").generateKey();
            Path key1Path = keys1.resolve("key" + j + ".bin");
            Path key2Path = keys2.resolve("key" + j + ".bin");

            Files.write(key1Path, key.getEncoded());
            Files.write(key2Path, key.getEncoded());
        }
    }

    @Test
    void directoriesMatch_success() throws IOException{
        Assertions.assertTrue(
                LocalDirectoryHelper.directoriesMatch(filledDir1, filledDir2)
        );
    }

    @Test
    void directoriesMatch_manifestDoesNotMatch() throws IOException {
        Path manifest = filledDir1.resolve("manifest");

        Files.write(
                manifest,
                List.of("a"),
                StandardOpenOption.APPEND
        );

        Assertions.assertFalse(
                LocalDirectoryHelper.directoriesMatch(filledDir1, filledDir2)
        );
    }

    @Test
    void directoriesMatch_oneKeyDoesNotMatch() throws IOException {
        Path key = filledDir2.resolve("keys/key50.bin");

        byte[] keyBytes = Files.readAllBytes(key);

        keyBytes[10] += 1;

        Files.write(
                key,
                keyBytes
        );

        Assertions.assertFalse(
                LocalDirectoryHelper.directoriesMatch(filledDir1, filledDir2)
        );
    }

    @Test
    void deepCopy_success(@TempDir Path tempDir) throws IOException {
        LocalDirectoryHelper.deepCopy(filledDir1, tempDir);

        Assertions.assertTrue(
                LocalDirectoryHelper.directoriesMatch(filledDir1, tempDir)
        );
    }

    @Test
    void deleteDirectory_success() throws IOException {
        LocalDirectoryHelper.deleteDirectory(filledDir1);

        Assertions.assertFalse(
                LocalDirectoryHelper.directoriesMatch(filledDir1, filledDir2)
        );

        Assertions.assertTrue(
                Files.notExists(filledDir1)
        );
    }
}
