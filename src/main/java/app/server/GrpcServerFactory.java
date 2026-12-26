package app.server;

import app.api.KeyManagementServiceImpl;
import app.config.AppConfig;
import app.key.KeyService;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.netty.shaded.io.netty.handler.ssl.SslContext;

import javax.net.ssl.SSLException;
import java.io.File;

public class GrpcServerFactory {

    public static Server create(GrpcServerConfig serverConfig, KeyService keyService, AppConfig appConfig) throws SSLException {
        serverConfig.validate();

        if (!serverConfig.isTlsEnabled()) {
            return noTLS(serverConfig, keyService, appConfig);
        }

        if (!serverConfig.isTlsClientAuthRequired()) {
            return pureTLS(serverConfig, keyService, appConfig);
        }

        return mTLS(serverConfig, keyService, appConfig);
    }

    private static Server noTLS(GrpcServerConfig serverConfig, KeyService keyService, AppConfig appConfig) {
        return NettyServerBuilder
                .forPort(serverConfig.getGrpcPort())
                .addService(new KeyManagementServiceImpl(keyService, appConfig))
                .build();
    }

    private static Server pureTLS(GrpcServerConfig serverConfig, KeyService keyService, AppConfig appConfig) throws SSLException {
        File certificate = serverConfig.getTlsCertificatePath().toFile();
        File privateKey = serverConfig.getTlsPrivateKeyPath().toFile();

        SslContext sslContext = GrpcSslContexts.forServer(
                certificate,
                privateKey
        ).build();

        return NettyServerBuilder
                .forPort(serverConfig.getGrpcPort())
                .sslContext(sslContext)
                .addService(new KeyManagementServiceImpl(keyService, appConfig))
                .build();
    }

    private static Server mTLS(GrpcServerConfig serverConfig, KeyService keyService, AppConfig appConfig) throws SSLException {
        File certificate = serverConfig.getTlsCertificatePath().toFile();
        File privateKey = serverConfig.getTlsPrivateKeyPath().toFile();
        File trustCert = serverConfig.getTlsTrustCertificatePath().toFile();

        SslContext sslContext = GrpcSslContexts
                .forServer(certificate, privateKey)
                .trustManager(trustCert)
                .build();

        return NettyServerBuilder
                .forPort(serverConfig.getGrpcPort())
                .sslContext(sslContext)
                .addService(new KeyManagementServiceImpl(keyService, appConfig))
                .build();
    }
}
