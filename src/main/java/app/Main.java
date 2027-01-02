package app;

import app.config.AppConfig;
import app.config.Env;
import app.key.KeyService;
import app.keystore.KekStorage;
import app.keystore.KekManager;
import app.keystore.Manifest;
import app.keystore.dto.KekIntegrityReport;
import app.logging.Debug;
import app.server.GrpcServerConfig;
import app.server.GrpcServerFactory;
import io.grpc.Server;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class Main {

    private static KekManager kekManager;

    private static Server grpcServer;

    private static boolean shuttingDown = false;

    static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(
                new Thread(Main::onClose)
        );
        try {
            build(args);
        } catch (IOException | GeneralSecurityException ex) {
            throw new RuntimeException("Fatal exception on startup: " + ex);
        }
    }

    static void build(String[] args) throws IOException, GeneralSecurityException {
        Env env = new Env();

        AppConfig appConfig = AppConfig.fromEnv(env);

        KekStorage kekStorage = new KekStorage(appConfig.getKeysDirectory());

        Manifest manifest = new Manifest(appConfig.getManifestPath());

        kekManager = new KekManager(kekStorage, manifest);

        KeyService keyService = new KeyService(kekManager);

        GrpcServerConfig serverConfig = new GrpcServerConfig()
                .setGrpcPort(appConfig.getGrpcPort())
                .setTlsEnabled(appConfig.isTlsEnabled())
                .setTlsClientAuthRequired(appConfig.isTlsClientAuthRequired())
                .setTlsCertificatePath(appConfig.getTlsCertificatePath())
                .setTlsPrivateKeyPath(appConfig.getTlsPrivateKeyPath())
                .setTlsTrustCertificatePath(appConfig.getTlsTrustCertificatePath());

        grpcServer = GrpcServerFactory.create(serverConfig, keyService);

        try {
            //Would be nice making this limit a 3 per day or something like that.

            Debug.log("Starting the gRPC server.");

            for (int i = 0; i <= 3; i++) {
                grpcServer.start();

                grpcServer.awaitTermination();

                if (shuttingDown) return;

                Debug.log("gRPC server stopped.");
            }

            Debug.log("Server restarts cap of 3 was reached.");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } finally {
            onClose();
        }
    }

    synchronized static void onClose() {
        if (shuttingDown) return;

        shuttingDown = true;

        Debug.log("onClose called.");

        Debug.log("Initiating graceful gRPC shutdown.");
        grpcServer.shutdown();

        try {
            if (!grpcServer.awaitTermination(30, TimeUnit.SECONDS)) {
                Debug.log("Graceful shutdown took more than 30 seconds, initiating forced gRPC shutdown.");

                grpcServer.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Debug.log("Graceful shutdown was interrupted, initiating forced gRPC shutdown.");

            Thread.currentThread().interrupt();
            grpcServer.shutdownNow();
        }

        Debug.log("Writing down reportList.");
        List<KekIntegrityReport> reportList = kekManager.getIntegrityReport();

        boolean requiresSaving = false;
        for (KekIntegrityReport report : reportList) {
            if (report.getStatus() != KekIntegrityReport.Status.SUCCESS) {
                requiresSaving = true;
                break;
            }
        }

        if (requiresSaving) {
            Debug.log("Found issues with at least one KEK, attempting to save.");

            kekManager.saveAll();
            reportList = kekManager.getIntegrityReport();
        }

        Debug.log("Printing KEK reports...");
        for (KekIntegrityReport report : reportList) {
            Debug.log(report.toString());
        }

        Debug.log("Shutting down.");
    }
}