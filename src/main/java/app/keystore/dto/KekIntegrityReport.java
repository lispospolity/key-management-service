package app.keystore.dto;

public class KekIntegrityReport {

    public enum Status{SUCCESS, PERMISSIONS_ISSUE, INCORRECT_KEY, FILE_NOT_FOUND, FAIL}

    private final int kekVersion;

    private final boolean valid;
    public boolean isValid() {
        return valid;
    }

    private Status status;
    public Status getStatus() {
        return status;
    }

    private final String message;

    public KekIntegrityReport(int kekVersion, Status status, String message) {
        this.kekVersion = kekVersion;

        this.valid = status == Status.SUCCESS;

        this.status = status;

        this.message = message;
    }

    @Override
    public String toString() {
        if (valid) {
            return String.format("KEK version: %d, valid: true", kekVersion);
        } else {
            return String.format("KEK version: %d, valid: %b, message: %s", kekVersion, false, message);
        }
    }
}
