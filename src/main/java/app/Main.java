package app;

import app.api.KeyManagementServiceImpl;
import app.config.AppConfig;
import app.config.Env;
import app.key.KeyService;
import app.keystore.FileKekStorage;
import app.keystore.KekManager;
import app.keystore.dto.KekIntegrityReport;
import app.logging.Debug;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.Server;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class Main {
    private static AppConfig appConfig;

    private static KekManager kekManager;
    static void main(String[] args) {
        try {
            build(args);
        } catch (IOException ex) {
            throw new RuntimeException("Fatal exception on startup: " + ex);
        }
    }

    static void build(String[] args) throws IOException {
        Env env = new Env();

        appConfig = new AppConfig(env);

        FileKekStorage kekStorage = new FileKekStorage(appConfig);

        kekManager = new KekManager(kekStorage);

        KeyService keyService = new KeyService(kekManager);
    }
}