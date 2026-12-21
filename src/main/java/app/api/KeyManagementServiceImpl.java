package app.api;
import app.config.AppConfig;
import app.grpc.KeyManagementServiceGrpc;
import app.grpc.WrapRequest;
import app.grpc.WrapResponse;
import app.key.KeyService;
import io.grpc.stub.StreamObserver;

public class KeyManagementServiceImpl
        extends KeyManagementServiceGrpc.KeyManagementServiceImplBase {

    private final KeyService keyService;

    public KeyManagementServiceImpl(KeyService keyService, AppConfig appConfig) {
        this.keyService = keyService;


    }

    @Override
    public void wrap(
            WrapRequest request,
            StreamObserver<WrapResponse> responseObserver
    ) {

    }
}
