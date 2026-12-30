package app.backup.local;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class LocalDirectoryHelper {

    /**
     * @param source is assumed to already exist.
     * @param target will be filled with files from source
     * @throws IOException
     */
    public static void deepCopy(Path source, Path target) throws IOException {
        Files.createDirectories(target);

        try (Stream<Path> paths = Files.walk(source)) {
            for (Path path : paths.toList()) {
                Path destination = target.resolve(
                        source.relativize(path)
                );

                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.copy(path, destination);
                }
            }
        }
    }

    public static boolean directoriesMatch(Path sourceDirectory, Path targetDirectory) throws IOException {
        if (!Files.isDirectory(sourceDirectory) || !Files.isDirectory(targetDirectory)) {
            return false;
        }

        try (Stream<Path> sourcePaths = Files.walk(sourceDirectory);
             Stream<Path> targetPaths = Files.walk(targetDirectory)) {

            Set<Path> sourceRelativePaths = sourcePaths
                    .map(sourceDirectory::relativize)
                    .collect(Collectors.toSet());

            Set<Path> targetRelativePaths = targetPaths
                    .map(targetDirectory::relativize)
                    .collect(Collectors.toSet());

            if (!sourceRelativePaths.equals(targetRelativePaths)) {
                return false;
            }

            for (Path relativePath : sourceRelativePaths) {
                Path sourcePath = sourceDirectory.resolve(relativePath);
                Path targetPath = targetDirectory.resolve(relativePath);

                if (Files.isRegularFile(sourcePath)) {
                    if (Files.mismatch(sourcePath, targetPath) != -1) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    public static void deleteDirectory(Path directory) throws IOException {
        if (!Files.exists(directory)) return;

        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
