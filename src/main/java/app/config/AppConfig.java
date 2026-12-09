package app.config;

import java.nio.file.Path;

public class AppConfig {
    public Path kekStoreDir;

    public AppConfig(Env env) {
        kekStoreDir = Path.of(env.getRequired("KEK_STORE_DIR"));
    }
}
