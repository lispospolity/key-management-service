package app.backup.local;

import app.backup.BackupStorage;
import app.backup.StorageRollbackFailedException;
import app.logging.Debug;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class LocalBackupStorage implements BackupStorage {
    private final Path kmsDataDirectory;
    private final Path backupDirectoryPath;

    private long newestTimestamp = 0;
    private static final Pattern backupName = Pattern.compile("kms-backup-(\\d+)");

    public LocalBackupStorage(Path kmsDataDirectory, Path backupDirectoryPath) {
        this.kmsDataDirectory = kmsDataDirectory.toAbsolutePath();

        this.backupDirectoryPath = backupDirectoryPath.toAbsolutePath();
    }

    private Map<Long, Path> getBackupMap(Path backupDirectory) throws IOException {
        Map<Long, Path> backupMap = new HashMap<>();

        try (Stream<Path> paths = Files.list(backupDirectory)) {
            for (Path path : paths.toList()) {
                Matcher matcher = backupName.matcher(path.getFileName().toString());

                if (!matcher.matches()) {
                    Debug.log("Backups folder contains unexpected paths: " + path);
                    continue;
                }

                long timestamp;
                try {
                    timestamp = Long.parseLong(matcher.group(1));
                } catch (NumberFormatException ex) {
                    Debug.log("Invalid backup timestamp: " + path);
                    continue;
                }

                if (backupMap.containsKey(timestamp)) {
                    throw new IOException("Backups folder contains a duplicate of backup: " + path);
                }

                backupMap.put(timestamp, path);

                if (timestamp > newestTimestamp) newestTimestamp = timestamp;
            }
        }
        if (backupMap.isEmpty()) throw new IOException("Found no legitimate backups.");

        return backupMap;
    }

    @Override
    public void save() throws IOException {
        atomicSave();
    }

    private void atomicSave() throws IOException {
        if (!Files.isDirectory(kmsDataDirectory)) {
            throw new IOException("Provided kmsDataDirectory is not a directory.");
        }

        Files.createDirectories(backupDirectoryPath);

        long timeNow = System.currentTimeMillis();

        Path tempBackupPath = backupDirectoryPath.resolve("kms-backup-" + timeNow + "-tmp");
        Path backupPath = backupDirectoryPath.resolve("kms-backup-" + timeNow);

        copyToTemporary(kmsDataDirectory, tempBackupPath);

        Files.move(
                tempBackupPath,
                backupPath,
                StandardCopyOption.ATOMIC_MOVE
        );

        if (!LocalDirectoryHelper.directoriesMatch(kmsDataDirectory, backupPath)) {
            LocalDirectoryHelper.deleteDirectory(backupPath);
            throw new IOException("For some reason atomic move failed and those directories don't match.");
        }
    }

    @Override
    public void pull() throws IOException {
        Map<Long, Path> backupMap = getBackupMap(backupDirectoryPath);

        atomicPull(backupMap);
    }

    private void atomicPull(Map<Long, Path> backupMap) throws IOException {
        Path mainScope = kmsDataDirectory.getParent();

        Path newestBackup = backupMap.get(newestTimestamp);
        Path temporaryPath = mainScope.resolve("kms-data-tmp");

        copyToTemporary(newestBackup, temporaryPath);

        Path newKmsDataDir = mainScope.resolve("kms-data-faulty");

        Files.move(
                kmsDataDirectory,
                newKmsDataDir,
                StandardCopyOption.ATOMIC_MOVE
        );

        try {
            Files.move(
                    temporaryPath,
                    kmsDataDirectory,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } catch (IOException ex) {
            try {
                Files.move(
                        newKmsDataDir,
                        kmsDataDirectory,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (IOException e) {
                ex.addSuppressed(e);
                throw new StorageRollbackFailedException(ex);
            }
            throw ex;
        }
    }

    /**
     * handles all of the copying and deleting if copying failed
     */
    private void copyToTemporary(Path source, Path temporary) throws IOException {
        try {
            LocalDirectoryHelper.deepCopy(source, temporary);

            if (!LocalDirectoryHelper.directoriesMatch(source, temporary)) {
                throw new IOException("Temporary backup does not match the source directory.");
            }
        } catch (IOException ex) {
            try {
                LocalDirectoryHelper.deleteDirectory(temporary);
            } catch (IOException e) {
                ex.addSuppressed(e);
                throw new StorageRollbackFailedException(ex);
            }
            throw ex;
        }
    }
}
