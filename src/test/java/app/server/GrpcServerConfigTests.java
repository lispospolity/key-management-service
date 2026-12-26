package app.server;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class GrpcServerConfigTests {

    @Test
    void validate_incorrectBooleans() {
        GrpcServerConfig config = new GrpcServerConfig()
                .setGrpcPort(1)
                .setTlsEnabled(false)
                .setTlsClientAuthRequired(true);

        Assertions.assertThrows(
                IllegalStateException.class,
                config::validate
                );
    }

    @Test
    void validate_emptyValues() {
        GrpcServerConfig config = new GrpcServerConfig();

        Assertions.assertThrows(
                IllegalStateException.class,
                config::validate
        );
    }

    @Test
    void validate_wrongPorts() {
        GrpcServerConfig config = new GrpcServerConfig()
                .setGrpcPort(0);

        Assertions.assertThrows(
                IllegalStateException.class,
                config::validate
        );


        config = new GrpcServerConfig()
                .setGrpcPort(100000);

        Assertions.assertThrows(
                IllegalStateException.class,
                config::validate
        );
    }

    @Test
    void validate_nullPathsOnlyTLS() {
        GrpcServerConfig config = new GrpcServerConfig()
                .setGrpcPort(1)
                .setTlsEnabled(true);

        Assertions.assertThrows(
                IllegalStateException.class,
                config::validate
        );
    }
}
