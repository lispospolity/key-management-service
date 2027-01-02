package app.keystore;

import app.key.Envelope;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Manifest {
    private final Path manifestPath;

    private final Map<Integer, Envelope> registeredVersions = new HashMap<>();

    private int formatVersion = 1;

    public List<Integer> getRegisteredVersions() {
        return List.copyOf(registeredVersions.keySet());
    }

    public @Nullable Envelope getEnvelopeByKekVersion(int version) {
        return registeredVersions.get(version);
    }

    public Manifest(Path manifestPath) throws IOException {
        this.manifestPath = manifestPath;

        init();
    }

    private void init() throws IOException {
        if (Files.notExists(manifestPath)) {
            Files.createDirectories(manifestPath.getParent());

            Files.createFile(manifestPath);
            Files.write(manifestPath, List.of("formatVersion=" + formatVersion));
            return;
        }

        if (!Files.isRegularFile(manifestPath)) {
            throw new IllegalStateException("Manifest path exists but does not point to a regular file.");
        }

        List<String> versionsStr = Files.readAllLines(manifestPath);

        Pattern firstLinePattern = Pattern.compile("formatVersion=(\\d+)");
        Matcher firstLineMatcher = firstLinePattern.matcher(versionsStr.getFirst());
        if (!firstLineMatcher.matches()) throw new IllegalStateException("Could not find a proper formatVersion.");

        formatVersion = Integer.parseInt(firstLineMatcher.group(1));

        switch (formatVersion) {
            case 1 -> {
                Pattern kekPattern = Pattern.compile("(\\d+): (.+)");

                for (int i = 1; i < versionsStr.size(); i++) {
                    String line = versionsStr.get(i);
                    Matcher kekMatcher = kekPattern.matcher(line);

                    if (!kekMatcher.matches()) {
                        throw new IllegalStateException("Kek line " + i + " does not match pattern " + kekPattern);
                    }

                    int kekVersion = Integer.parseInt(kekMatcher.group(1));
                    String base64 = kekMatcher.group(2);

                    Envelope envelope = new Envelope(base64);

                    registeredVersions.put(kekVersion, envelope);
                }
            }
            default -> throw new IllegalStateException("Format version " + formatVersion + " is not supported.");
        }
    }

    /**
     *
     * @param version cannot be negative nor a duplicate
     * @throws IOException when something goes wrong with saving the new manifest to a file
     * @throws IllegalArgumentException if the version is negative or already registered
     */
    public void addVersion(int version, Envelope envelope) throws IOException {
        if (version < 0) {
            throw new IllegalArgumentException("KEK version cannot be negative.");
        }

        if (registeredVersions.containsKey(version)) {
            throw new IllegalArgumentException("Attempted to add a duplicated version to manifest.");
        }

        registeredVersions.put(version, envelope);

        try {
            saveAll();
        } catch (IOException ex) {
            registeredVersions.remove(version);
            throw ex;
        }

    }

    private void saveAll() throws IOException {
        List<String> lines = new ArrayList<>();

        lines.addFirst("formatVersion=" + formatVersion);

        for (int num : registeredVersions.keySet()) {
            Envelope envelope = registeredVersions.get(num);
            lines.add(num + ": " + envelope.toBase64());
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
