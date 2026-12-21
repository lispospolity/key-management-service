package app.config;

import java.nio.file.Path;

public class AppConfig {
    public Path kekStoreDir;

    public int grpcPort = 9090;

    public AppConfig(Env env) {
        kekStoreDir = Path.of(env.getRequired("KEK_STORE_DIR"));

        grpcPort = Integer.parseInt(
                env.getOrDefault("GRPC_SERVER_PORT", String.valueOf(grpcPort))
        );
    }
}
