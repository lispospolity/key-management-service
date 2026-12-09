package app;

import app.api.KmsController;
import app.config.AppConfig;
import app.config.Env;
import app.key.KeyService;
import app.keystore.FileKekStorage;
import app.keystore.KekManager;

import java.io.IOException;

public class Main {
    static void main(String[] args) {
        try {
            build(args);
        } catch (IOException ex) {
            throw new RuntimeException("Fatal exception on startup: " + ex);
        }
    }

    static void build(String[] args) throws IOException {
        Env env = new Env();

        AppConfig appConfig = new AppConfig(env);

        FileKekStorage kekStorage = new FileKekStorage(appConfig);

        KekManager kekManager = new KekManager(kekStorage);

        KeyService keyService = new KeyService(kekManager);

        KmsController kmsController = new KmsController(keyService, appConfig);
    }
}