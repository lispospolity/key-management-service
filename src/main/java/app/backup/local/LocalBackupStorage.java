package app.backup.local;

import app.backup.BackupStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class LocalBackupStorage implements BackupStorage {
    private final Path kmsDataDirectory;
    private final Path backupDirectoryPath;

    public LocalBackupStorage(Path kmsDataDirectory, Path backupDirectoryPath) {
        this.kmsDataDirectory = kmsDataDirectory;

        this.backupDirectoryPath = backupDirectoryPath;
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
        throw new UnsupportedOperationException("Pull is not implemented yet.");
    }

    private void atomicPull() throws IOException {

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
            }
            throw ex;
        }
    }
}
