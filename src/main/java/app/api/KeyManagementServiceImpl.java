package app.api;
import app.config.AppConfig;
import app.grpc.*;
import app.key.KeyService;
import app.key.dto.RewrapServiceResponse;
import app.key.dto.UnwrapServiceResponse;
import app.key.dto.WrapServiceResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import app.dto.Result;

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
        Result result = keyService.wrap(request.getKey(), request.getKeyId());

        switch (result.error()) {
            case SUCCESS -> {
                if (!(result.response() instanceof WrapServiceResponse serviceResponse)) {
                    responseObserver.onError(
                            Status.INTERNAL.asRuntimeException()
                    ); //this should never be reached, but there will be a failsafe either way in case I mess up
                    return;
                }

                responseObserver.onNext(WrapResponse.newBuilder()
                        .setEncryptedKey(serviceResponse.wrappedKeyBase64())
                        .setKeyId(serviceResponse.keyId())
                        .build()
                );
                responseObserver.onCompleted();
            }
            case INVALID_KEY, INVALID_ENVELOPE ->
                    responseObserver.onError(
                        Status.INVALID_ARGUMENT
                                .withDescription(result.response().getMessage())
                                .asRuntimeException()
            );
            case KEY_NOT_FOUND ->
                    responseObserver.onError(
                        Status.NOT_FOUND
                                .withDescription(result.response().getMessage())
                                .asRuntimeException()
            );
            case STORAGE_ERROR, INTERNAL, CRYPTOGRAPHIC_ERROR ->
                    responseObserver.onError(
                        Status.INTERNAL
                                .withDescription(result.response().getMessage())
                                .asRuntimeException()
            );
            case null, default -> responseObserver.onError(
                    Status.UNIMPLEMENTED.asRuntimeException()
            );
        }
    }

    @Override
    public void unwrap(
            UnwrapRequest request,
            StreamObserver<UnwrapResponse> responseObserver
    ) {
        Result result = keyService.unwrap(request.getEncryptedKey(), request.getKeyId());

        switch (result.error()) {
            case SUCCESS -> {
                if (!(result.response() instanceof UnwrapServiceResponse serviceResponse)) {
                    responseObserver.onError(
                            Status.INTERNAL.asRuntimeException()
                    );
                    return;
                }

                responseObserver.onNext(UnwrapResponse.newBuilder()
                                .setKeyId(serviceResponse.keyId())
                                .setKey(serviceResponse.unwrappedKeyBase64())
                                .build()
                );
                responseObserver.onCompleted();
            }
            case INVALID_KEY, INVALID_ENVELOPE ->
                    responseObserver.onError(
                            Status.INVALID_ARGUMENT
                                    .withDescription(result.response().getMessage())
                                    .asRuntimeException()
                    );
            case KEY_NOT_FOUND ->
                    responseObserver.onError(
                            Status.NOT_FOUND
                                    .withDescription(result.response().getMessage())
                                    .asRuntimeException()
                    );
            case STORAGE_ERROR, INTERNAL, CRYPTOGRAPHIC_ERROR ->
                    responseObserver.onError(
                            Status.INTERNAL
                                    .withDescription(result.response().getMessage())
                                    .asRuntimeException()
                    );
            case null, default -> responseObserver.onError(
                    Status.UNIMPLEMENTED.asRuntimeException()
                    );
        }
    }

    @Override
    public void rewrap(
            RewrapRequest request,
            StreamObserver<RewrapResponse> responseObserver
    ) {
        Result result = keyService.rewrap(request.getEncryptedKey(), request.getKeyId());

        switch (result.error()) {
            case SUCCESS -> {
                if (!(result.response() instanceof RewrapServiceResponse serviceResponse)) {
                    responseObserver.onError(
                            Status.INTERNAL.asRuntimeException()
                    );
                    return;
                }

                responseObserver.onNext(RewrapResponse.newBuilder()
                        .setKeyId(serviceResponse.keyId())
                        .setEncryptedKey(serviceResponse.wrappedKeyBase64())
                        .build()
                );
                responseObserver.onCompleted();
            }
            case INVALID_KEY, INVALID_ENVELOPE ->
                    responseObserver.onError(
                            Status.INVALID_ARGUMENT
                                    .withDescription(result.response().getMessage())
                                    .asRuntimeException()
                    );
            case KEY_NOT_FOUND ->
                    responseObserver.onError(
                            Status.NOT_FOUND
                                    .withDescription(result.response().getMessage())
                                    .asRuntimeException()
                    );
            case STORAGE_ERROR, INTERNAL, CRYPTOGRAPHIC_ERROR ->
                    responseObserver.onError(
                            Status.INTERNAL
                                    .withDescription(result.response().getMessage())
                                    .asRuntimeException()
                    );
            case null, default -> responseObserver.onError(
                    Status.UNIMPLEMENTED.asRuntimeException()
            );
        }
    }
}
