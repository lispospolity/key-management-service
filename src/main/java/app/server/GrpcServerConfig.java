package app.server;

import java.nio.file.Files;
import java.nio.file.Path;

public class GrpcServerConfig {
    private int grpcPort;

    public GrpcServerConfig setGrpcPort(int grpcPort) {
        this.grpcPort = grpcPort;

        return this;
    }

    public int getGrpcPort() {
        return grpcPort;
    }


    private boolean tlsEnabled = false;

    public GrpcServerConfig setTlsEnabled(boolean tlsEnabled) {
        this.tlsEnabled = tlsEnabled;

        return this;
    }

    public boolean isTlsEnabled() {
        return tlsEnabled;
    }


    private boolean tlsClientAuthRequired = false;

    public GrpcServerConfig setTlsClientAuthRequired(boolean tlsClientAuthRequired) {
        this.tlsClientAuthRequired = tlsClientAuthRequired;

        return this;
    }

    public boolean isTlsClientAuthRequired() {
        return tlsClientAuthRequired;
    }


    private Path tlsCertificatePath;

    public GrpcServerConfig setTlsCertificatePath(Path tlsCertificatePath) {
        this.tlsCertificatePath = tlsCertificatePath;

        return this;
    }

    public Path getTlsCertificatePath() {
        return tlsCertificatePath;
    }


    private Path tlsPrivateKeyPath;

    public GrpcServerConfig setTlsPrivateKeyPath(Path tlsPrivateKeyPath) {
        this.tlsPrivateKeyPath = tlsPrivateKeyPath;

        return this;
    }

    public Path getTlsPrivateKeyPath() {
        return tlsPrivateKeyPath;
    }


    private Path tlsTrustCertificatePath;

    public GrpcServerConfig setTlsTrustCertificatePath(Path tlsTrustCertificatePath) {
        this.tlsTrustCertificatePath = tlsTrustCertificatePath;

        return this;
    }

    public Path getTlsTrustCertificatePath() {
        return tlsTrustCertificatePath;
    }


    public void validate() {
        if (grpcPort < 1 || grpcPort > 65535) {
            throw new IllegalStateException("Provided port is invalid");
        }

        if (!tlsEnabled && tlsClientAuthRequired) {
            throw new IllegalStateException("Client authentication requires TLS to be enabled.");
        }

        if (tlsEnabled) {
            validatePath(tlsCertificatePath, "Certificate");

            validatePath(tlsPrivateKeyPath, "Private key");
        }

        if (tlsClientAuthRequired) {
            validatePath(tlsTrustCertificatePath, "Trust certificate");
        }
    }

    private void validatePath(Path path, String description) {
        if (path == null) {
            throw new IllegalStateException(description + " path is required.");
        }

        if (!Files.exists(path)) {
            throw new IllegalStateException(description + " file does not exist: " + path);
        }

        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException(description + " path is not a regular file: " + path);
        }

        if (!Files.isReadable(path)) {
            throw new IllegalStateException(description + "file is not readable: " + path);
        }
    }
}
