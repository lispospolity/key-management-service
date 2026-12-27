package app.config;

import java.nio.file.Path;

public class AppConfig {
    public Path kmsDataDir;
    public Path keysDirectory;

    public int grpcPort = 9090;
    public boolean tlsEnabled = false;
    public boolean tlsClientAuthRequired = false;
    public Path tlsCertificatePath;
    public Path tlsPrivateKeyPath;
    public Path tlsTrustCertificatePath;

    public AppConfig(Env env) {
        kmsDataDir = Path.of(env.getRequired("KMS_DATA_DIRECTORY"));
        keysDirectory = kmsDataDir.resolve("keys");

        grpcPort = Integer.parseInt(
                env.getOrDefault("GRPC_SERVER_PORT", String.valueOf(grpcPort))
        );
        tlsEnabled = Boolean.parseBoolean(
                env.getOrDefault("GRPC_TLS_ENABLED", String.valueOf(tlsEnabled))
        );
        tlsClientAuthRequired = tlsEnabled && Boolean.parseBoolean(
                env.getOrDefault("GRPC_TLS_CLIENT_AUTH_REQUIRED", String.valueOf(tlsClientAuthRequired))
        );
        if (tlsEnabled) {
            tlsCertificatePath = Path.of(env.getRequired("GRPC_TLS_CERT_PATH"));
            tlsPrivateKeyPath = Path.of(env.getRequired("GRPC_TLS_PRIVATE_KEY_PATH"));
        }
        if (tlsClientAuthRequired) {
            tlsTrustCertificatePath = Path.of(env.getRequired("GRPC_TLS_TRUST_CERT_PATH"));
        }
    }
}
