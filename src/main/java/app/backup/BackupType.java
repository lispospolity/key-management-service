package app.backup;

import java.util.Locale;

public enum BackupType {
    NONE, LOCAL, SMB, SFTP;

    public static BackupType fromString(String value) {
        if (value == null)
            throw new IllegalArgumentException("BackupType cannot be null.");

        return switch (value.toLowerCase(Locale.ROOT)) {
            case "none" -> NONE;
            case "local" -> LOCAL;
            case "smb", "smbd", "samba" -> SMB;
            case "sftp" -> SFTP;
            default -> {
                throw new IllegalArgumentException("Incorrect value on backupType: " + value);
            }
        };
    }
}

