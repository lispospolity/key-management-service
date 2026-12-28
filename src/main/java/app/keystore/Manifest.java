package app.keystore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class Manifest {
    private final Path manifestPath;

    private final List<Integer> registeredVersions = new ArrayList<>();

    public List<Integer> getRegisteredVersions() {
        return List.copyOf(registeredVersions);
    }

    public Manifest(Path manifestPath) throws IOException {
        this.manifestPath = manifestPath;

        init();
    }

    private void init() throws IOException {
        if (Files.notExists(manifestPath)) {
            Files.createDirectories(manifestPath.getParent());

            Files.createFile(manifestPath);
            return;
        }

        if (!Files.isRegularFile(manifestPath)) {
            throw new IllegalStateException("Manifest path exists but does not point to a regular file.");
        }

        List<String> versionsStr = Files.readAllLines(manifestPath);

        for (String versionStr : versionsStr) {
            int version;

            try {
                version = Integer.parseInt(versionStr);
            } catch (NumberFormatException ex) {
                throw new IOException("Invalid version in manifest.", ex);
            }

            if (version < 0 || registeredVersions.contains(version)) {
                throw new IOException("Invalid manifest contents: " + versionStr);
            }

            registeredVersions.add(version);
        }
    }

    /**
     *
     * @param version cannot be negative nor a duplicate
     * @throws IOException when something goes wrong with saving the new manifest to a file
     * @throws IllegalArgumentException if the version is negative or already registered
     */
    public void addVersion(int version) throws IOException {
        if (version < 0) {
            throw new IllegalArgumentException("KEK version cannot be negative.");
        }

        if (registeredVersions.contains(version)) {
            throw new IllegalArgumentException("Attempted to add a duplicated version to manifest.");
        }

        registeredVersions.add(version);

        try {
            saveAll();
        } catch (IOException ex) {
            registeredVersions.remove(version);
            throw ex;
        }

    }

    private void saveAll() throws IOException {
        List<String> lines = new ArrayList<>();

        for (int num : registeredVersions) {
            lines.add(String.valueOf(num));
        }

        Path parentDirPath = manifestPath.getParent();

        Path tempPath = parentDirPath.resolve("manifest.tmp");

        Files.write(
                tempPath,
                lines
        );

        Files.move(
                tempPath,
                manifestPath,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
                );
    }
}
