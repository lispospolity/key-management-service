package app.keystore;

import app.key.Kek;
import app.keystore.dto.KekIntegrityReport;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class KekStorage {
    private final Path keysDirectory;

    private static final Pattern kekFilePattern = Pattern.compile("kek-v(\\d+)\\.bin");

    public KekStorage(Path keysDirectory) throws IOException {
        Objects.requireNonNull(keysDirectory);

        Files.createDirectories(keysDirectory);

        if (!Files.isDirectory(keysDirectory)) throw new IOException("Provided path is not a directory.");

        this.keysDirectory = keysDirectory;
    }

    /**
     * @return Map of KEKs indexed by their versions.
     *         Empty map if no matching key files are found.
     * @throws IOException if the directory or any matching key file cannot be read,
     *         or if a matching file has an invalid version.
     * @throws IllegalArgumentException if a key has an invalid length
     *         or a duplicate KEK version is found.
     */
    public Map<Integer, Kek> getAll() throws IOException, IllegalArgumentException {
        HashMap<Integer, Kek> keys = new HashMap<>();

        try (Stream<Path> files = Files.list(keysDirectory)) {
            for (Path path : files.toList()) {
                Integer ver = getVersion(path);
                if (ver == null) continue;

                if (keys.putIfAbsent(ver, loadKekFromPath(path, ver)) != null) {
                    throw new IllegalArgumentException("Duplicate KEK version: " + ver);
                }
            }
        }

        return Map.copyOf(keys);
    }

    public byte[] getBytesByVersion(Integer version) throws IOException {
        Path keyPath = keysDirectory.resolve("kek-v" + version + ".bin");

        return Files.readAllBytes(keyPath);
    }

    /**
     * @return version of the KEK by looking at the pattern in the path, or null when the pattern does not match
     */
    private @Nullable Integer getVersion(Path path) throws IOException {
        Matcher matcher = kekFilePattern.matcher(path.getFileName().toString());

        if (!matcher.matches()) return null;

        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ex) {
            throw new IOException(ex.getMessage());
        }
    }

    private Kek loadKekFromPath(Path path, Integer kekVersion) throws IOException, IllegalArgumentException {
        byte[] keyBytes = Files.readAllBytes(path);

        return new Kek(keyBytes, kekVersion);
    }

    /**
     * @param kek
     * @throws IOException when: <br>
     * a. something goes wrong while saving the kek, or <br>
     * b. saving goes "well" but the resulting file bytes are not equal to the requested kek bytes
     */
    public void saveKey(Kek kek) throws IOException {
        saveKeyAtomic(kek);
    }

    private void saveKeyNormal(Kek kek) throws IOException {
        Path path = keysDirectory.resolve("kek-v"+ kek.getVersion()+".bin");

        byte[] kekBytes = kek.getEncoded();
        Files.write(
                path,
                kekBytes,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
        );

        byte[] fileResult = Files.readAllBytes(path);

        if (Arrays.equals(kekBytes, fileResult)) return;

        Files.deleteIfExists(path);
        throw new IOException("Output file bytes aren't equal to the requested kek bytes.");

    }

    private void saveKeyAtomic(Kek kek) throws IOException {
        byte[] kekBytes = kek.getEncoded();

        Path tempPath = keysDirectory.resolve("kek-v" + kek.getVersion() + ".bin.tmp");
        Path path = keysDirectory.resolve("kek-v"+ kek.getVersion()+".bin");
        try {
            Files.write(
                    tempPath,
                    kekBytes,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );

            if (Files.exists(path)) throw new IOException("Unexpected file encountered on " + path.toAbsolutePath() + ".");

            Files.move(
                    tempPath,
                    path,
                    StandardCopyOption.ATOMIC_MOVE
            );

            byte[] fileResult = Files.readAllBytes(path);

            if (Arrays.equals(kekBytes, fileResult)) return;

            Files.deleteIfExists(path);
            throw new IOException("Output file bytes aren't equal to the requested kek bytes.");
        } finally {
            Files.deleteIfExists(tempPath);
        }
    }

    public KekIntegrityReport checkKeyIntegrity(Kek kek) {
        try {
            Path path = keysDirectory.resolve("kek-v"+kek.getVersion()+".bin");
            if (!Files.exists(path)) {
                return new KekIntegrityReport(
                        kek.getVersion(),
                        KekIntegrityReport.Status.FILE_NOT_FOUND,
                        "File does not exist."
                );
            }
            if (!Files.isReadable(path)) {
                return new KekIntegrityReport(
                        kek.getVersion(),
                        KekIntegrityReport.Status.PERMISSIONS_ISSUE,
                        "Could not read file."
                );
            }

            byte[] bytes = Files.readAllBytes(path);

            if (!Arrays.equals(kek.getEncoded(), bytes)) {
                return new KekIntegrityReport(
                        kek.getVersion(),
                        KekIntegrityReport.Status.INCORRECT_KEY,
                        "Contents of file do not match contents of KEK."
                );
            }

            return new KekIntegrityReport(
                    kek.getVersion(),
                    KekIntegrityReport.Status.SUCCESS,
                    "Key is stored correctly."
            );
        } catch (IOException ex) {
            return new KekIntegrityReport(
                    kek.getVersion(),
                    KekIntegrityReport.Status.FAIL,
                    "Failed to perform a check."
            );
        }
    }
}