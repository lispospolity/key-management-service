package app.config;

import app.backup.BackupType;

import java.nio.file.Path;
import java.util.Objects;

public class AppConfig {
    private final Path kmsDataDir;

    public Path getKmsDataDir() {
        return kmsDataDir;
    }

    private final Path keysDirectory;

    public Path getKeysDirectory() {
        return keysDirectory;
    }

    private final Path manifestPath;

    public Path getManifestPath() {
        return manifestPath;
    }

    private final int grpcPort;

    public int getGrpcPort() {
        return grpcPort;
    }

    private final boolean tlsEnabled;

    public boolean isTlsEnabled() {
        return tlsEnabled;
    }

    private final boolean tlsClientAuthRequired;

    public boolean isTlsClientAuthRequired() {
        return tlsClientAuthRequired;
    }

    private final Path tlsCertificatePath;

    public Path getTlsCertificatePath() {
        return tlsCertificatePath;
    }

    private final Path tlsPrivateKeyPath;

    public Path getTlsPrivateKeyPath() {
        return tlsPrivateKeyPath;
    }

    private final Path tlsTrustCertificatePath;

    public Path getTlsTrustCertificatePath() {
        return tlsTrustCertificatePath;
    }

    private final BackupType backupType;

    public BackupType getBackupType() {
        return backupType;
    }

    private final Path backupDirectoryPath;

    public Path getBackupDirectoryPath() {
        return backupDirectoryPath;
    }

    private AppConfig(Builder builder) {
        kmsDataDir = builder.kmsDataDir;
        keysDirectory = kmsDataDir.resolve("keys");
        manifestPath = kmsDataDir.resolve("manifest");

        grpcPort = builder.grpcPort;

        tlsEnabled = builder.tlsEnabled;
        tlsClientAuthRequired = builder.tlsClientAuthRequired;
        tlsCertificatePath = builder.tlsCertificatePath;
        tlsPrivateKeyPath = builder.tlsPrivateKeyPath;
        tlsTrustCertificatePath = builder.tlsTrustCertificatePath;

        backupType = builder.backupType;
        backupDirectoryPath = builder.backupDirectoryPath;
    }

    public static AppConfig fromEnv(Env env) {
        Builder builder = builder();
        builder.kmsDataDir(Path.of(env.getRequired("KMS_DATA_DIRECTORY")));

        int defaultGrpcPort = 9090;
        builder.grpcPort(Integer.parseInt(
                env.getOrDefault("GRPC_SERVER_PORT", String.valueOf(defaultGrpcPort))
        ));

        boolean defaultTlsEnabled = false;
        builder.tlsEnabled(Boolean.parseBoolean(
                env.getOrDefault("GRPC_TLS_ENABLED", String.valueOf(defaultTlsEnabled))
        ));

        boolean defaultTlsClientAuthRequired = false;
        builder.tlsClientAuthRequired(Boolean.parseBoolean(
                env.getOrDefault("GRPC_TLS_CLIENT_AUTH_REQUIRED", String.valueOf(defaultTlsClientAuthRequired))
        ));

        if (builder.tlsEnabled) {
            builder.tlsCertificatePath(Path.of(env.getRequired("GRPC_TLS_CERT_PATH")));
            builder.tlsPrivateKeyPath(Path.of(env.getRequired("GRPC_TLS_PRIVATE_KEY_PATH")));
        }

        if (builder.tlsClientAuthRequired) {
            builder.tlsTrustCertificatePath(Path.of(env.getRequired("GRPC_TLS_TRUST_CERT_PATH")));
        }

        builder.backupType(env.getRequired("BACKUP_TYPE"));
        switch (builder.backupType) {
            case NONE -> {}
            case LOCAL -> {
                builder.backupDirectoryPath(Path.of(env.getRequired("BACKUP_DIRECTORY")));
            }
            case SMB -> {
                throw new UnsupportedOperationException("SMB is not supported yet.");
            }
            case SFTP -> {
                throw new UnsupportedOperationException("SFTP is not supported yet.");
            }
        }

        return builder.build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Path kmsDataDir;

        public Builder kmsDataDir(Path kmsDataDir) {
            this.kmsDataDir = kmsDataDir;
            return this;
        }

        private int grpcPort = 9090;

        public Builder grpcPort(int port) {
            this.grpcPort = port;

            return this;
        }

        private boolean tlsEnabled = false;

        public Builder tlsEnabled(Boolean tlsEnabled) {
            this.tlsEnabled = tlsEnabled;

            return this;
        }

        private boolean tlsClientAuthRequired = false;

        public Builder tlsClientAuthRequired(boolean tlsClientAuthRequired) {
            this.tlsClientAuthRequired = tlsClientAuthRequired;

            return this;
        }

        private Path tlsCertificatePath;

        public Builder tlsCertificatePath(Path tlsCertificatePath) {
            this.tlsCertificatePath = tlsCertificatePath;

            return this;
        }

        private Path tlsPrivateKeyPath;

        public Builder tlsPrivateKeyPath(Path tlsPrivateKeyPath) {
            this.tlsPrivateKeyPath = tlsPrivateKeyPath;

            return this;
        }

        private Path tlsTrustCertificatePath;

        public Builder tlsTrustCertificatePath(Path tlsTrustCertificatePath) {
            this.tlsTrustCertificatePath = tlsTrustCertificatePath;

            return this;
        }

        private BackupType backupType = BackupType.NONE;

        public Builder backupType(String type) {
            this.backupType = BackupType.fromString(type);

            return this;
        }

        private Path backupDirectoryPath;

        public Builder backupDirectoryPath(Path backupDirectoryPath) {
            this.backupDirectoryPath = backupDirectoryPath;

            return this;
        }

        public AppConfig build() {
            Objects.requireNonNull(kmsDataDir);

            if (grpcPort < 1 || grpcPort > 65335) throw new IllegalArgumentException("Invalid port: " + grpcPort + ".");

            if (tlsEnabled) {
                Objects.requireNonNull(tlsCertificatePath);
                Objects.requireNonNull(tlsPrivateKeyPath);
            }

            if (tlsClientAuthRequired) {
                if (!tlsEnabled) throw new IllegalArgumentException("ClientAuth cannot be required when TLS is disabled.");

                Objects.requireNonNull(tlsTrustCertificatePath);
            }

            switch (backupType) {
                case NONE -> {}
                case LOCAL -> {
                    Objects.requireNonNull(backupDirectoryPath);
                }
                case SMB -> {
                    throw new UnsupportedOperationException("SMB is not supported yet.");
                }
                case SFTP -> {
                    throw new UnsupportedOperationException("SFTP is not supported yet.");
                }
            }

            return new AppConfig(this);
        }
    }
}
