package app.keystore;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ManifestTests {

    @Test
    void constructor_shouldCreateNewManifest(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Manifest manifest = new Manifest(manifestPath);

        Assertions.assertTrue(Files.isRegularFile(manifestPath));
    }

    @Test
    void constructor_shouldLoadExistingManifest(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        List<String> lines = List.of("0", "1", "2", "3", "4");

        Files.write(manifestPath, lines);

        Manifest manifest = new Manifest(manifestPath);

        List<Integer> expected = new ArrayList<>();
        for (String line : lines) {
            expected.add(Integer.parseInt(line));
        }

        List<Integer> manifestList = manifest.getRegisteredVersions();

        Assertions.assertTrue(expected.containsAll(manifestList));
        Assertions.assertTrue(manifestList.containsAll(expected));
    }

    @Test
    void constructor_shouldLoadEmptyManifest(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Files.createFile(manifestPath);

        Manifest manifest = new Manifest(manifestPath);

        List<Integer> manifestList = manifest.getRegisteredVersions();

        Assertions.assertTrue(manifestList.isEmpty());
    }

    @Test
    void constructor_shouldRejectDirectoryAsManifest(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Files.createDirectory(manifestPath);

        Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Manifest(manifestPath)
        );
    }

    @Test
    void constructor_shouldRejectNotNumberVersionFormat(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        List<String> lines = List.of("0", "1", "abc", "3", "4");

        Files.write(manifestPath, lines);

        Assertions.assertThrows(
                IOException.class,
                () -> new Manifest(manifestPath)
        );
    }

    @Test
    void constructor_shouldRejectNegativeVersions(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        List<String> lines = List.of("0", "1", "-1", "3", "4");

        Files.write(manifestPath, lines);

        Assertions.assertThrows(
                IOException.class,
                () -> new Manifest(manifestPath)
        );
    }

    @Test
    void constructor_shouldRejectDuplicateVersions(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        List<String> lines = List.of("0", "1", "1", "3", "4");

        Files.write(manifestPath, lines);

        Assertions.assertThrows(
                IOException.class,
                () -> new Manifest(manifestPath)
        );
    }

    @Test
    void addVersion_shouldAddFirstVersion(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Manifest manifest = new Manifest(manifestPath);

        manifest.addVersion(0);

        List<Integer> resultingList = manifest.getRegisteredVersions();
        Assertions.assertTrue(resultingList.contains(0));
        Assertions.assertEquals(1, resultingList.size());

        List<String> fileLines = Files.readAllLines(manifestPath);
        Assertions.assertEquals(1, fileLines.size());
        Assertions.assertTrue(fileLines.contains("0"));
    }

    @Test
    void addVersion_shouldRejectNegativeVersion(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Manifest manifest = new Manifest(manifestPath);

        Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> manifest.addVersion(-1)
        );
    }

    @Test
    void addVersion_shouldRejectDuplicateVersion(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Manifest manifest = new Manifest(manifestPath);

        manifest.addVersion(0);

        Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> manifest.addVersion(0)
        );
    }

    @Test
    void persistence_newManifestLoadsOldManifest(@TempDir Path tempDir) throws IOException {
        Path manifestPath = tempDir.resolve("manifest");

        Manifest manifest = new Manifest(manifestPath);

        manifest.addVersion(0);
        manifest.addVersion(1);

        List<Integer> firstList = manifest.getRegisteredVersions();

        manifest = new Manifest(manifestPath);

        List<Integer> secondList = manifest.getRegisteredVersions();

        Assertions.assertEquals(firstList, secondList);
    }
}
