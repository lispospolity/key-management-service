package app.config;

import java.nio.file.Path;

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

    public AppConfig(Env env) {
        kmsDataDir = Path.of(env.getRequired("KMS_DATA_DIRECTORY"));
        keysDirectory = kmsDataDir.resolve("keys");
        manifestPath = kmsDataDir.resolve("manifest");

        int defaultGrpcPort = 9090;
        grpcPort = Integer.parseInt(
                env.getOrDefault("GRPC_SERVER_PORT", String.valueOf(defaultGrpcPort))
        );
        boolean defaultTlsEnabled = false;
        tlsEnabled = Boolean.parseBoolean(
                env.getOrDefault("GRPC_TLS_ENABLED", String.valueOf(defaultTlsEnabled))
        );
        boolean defaultTlsClientAuthRequired = false;
        tlsClientAuthRequired = tlsEnabled && Boolean.parseBoolean(
                env.getOrDefault("GRPC_TLS_CLIENT_AUTH_REQUIRED", String.valueOf(defaultTlsClientAuthRequired))
        );
        if (tlsEnabled) {
            tlsCertificatePath = Path.of(env.getRequired("GRPC_TLS_CERT_PATH"));
            tlsPrivateKeyPath = Path.of(env.getRequired("GRPC_TLS_PRIVATE_KEY_PATH"));
        } else {
            tlsCertificatePath = null;
            tlsPrivateKeyPath = null;
        }
        if (tlsClientAuthRequired) {
            tlsTrustCertificatePath = Path.of(env.getRequired("GRPC_TLS_TRUST_CERT_PATH"));
        } else {
            tlsTrustCertificatePath = null;
        }
    }
}
