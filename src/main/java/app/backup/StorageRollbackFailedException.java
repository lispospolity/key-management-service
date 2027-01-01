package app.backup;

import java.io.IOException;

public class StorageRollbackFailedException extends IOException {
    public StorageRollbackFailedException(String message) {
        super(message);
    }

    public StorageRollbackFailedException(Throwable cause) {
        super(cause);
    }

    public StorageRollbackFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
