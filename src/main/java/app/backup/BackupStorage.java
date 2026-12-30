package app.backup;

import java.io.IOException;

public interface BackupStorage {
    /**
     * Saves the kmsDataDirectory into the chosen backup spot under a name:<br>
     * "kms-backup-&lt;unix timestamp&gt;"
     * @throws IOException when something goes wrong during the save
     */
    void save() throws IOException;

    /**
     * Pulls the latest backup to a kms-data-tmp directory inside the main scope
     * @throws IOException when something goes wrong during the pull
     */
    void pull() throws IOException;
}
