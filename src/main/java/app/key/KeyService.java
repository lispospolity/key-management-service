package app.key;

import app.dto.Result;
import app.dto.response.ErrorResponse;
import app.dto.response.Response;
import app.key.dto.RewrapServiceResponse;
import app.key.dto.UnwrapServiceResponse;
import app.key.dto.WrapServiceResponse;
import app.keystore.KekManager;
import app.logging.Debug;

import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;

public class KeyService {
    private final KekManager kekManager;

    public enum KeyServiceError {
        SUCCESS,
        INTERNAL,
        INVALID_KEY,
        KEY_NOT_FOUND,
        INVALID_ENVELOPE,
        CRYPTOGRAPHIC_ERROR,
        STORAGE_ERROR
    }

    public KeyService(KekManager kekManager) {
        this.kekManager = kekManager;
    }

    public Result wrap(String base64PlainDek, String keyId) {
        if (base64PlainDek == null || base64PlainDek.isBlank()) {
            Response response = new ErrorResponse(
                    false,
                    "Provided key cannot be empty."
            );
            return new Result(KeyServiceError.INVALID_KEY, response);
        }

        Kek kek = kekManager.getNewest();

        Cipher wrapper;
        try {
            wrapper = Cipher.getInstance("AES/KWP/NoPadding");
            wrapper.init(Cipher.WRAP_MODE, kek);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException ex) {
            return serverError(ex);
        }
        Dek dek;
        try {
            dek = new Dek(base64PlainDek);
        } catch (IllegalArgumentException ex) {
            Response response = new ErrorResponse(
                    false,
                    ex.getMessage()
            );
            return new Result(KeyServiceError.INVALID_KEY, response);
        }

        try {
            byte[] wrapped = wrapper.wrap(dek);

            Envelope envelope = new Envelope(Envelope.AES_ALGORITHM, kek.getVersion(), wrapped);

            Response response = new WrapServiceResponse(
                    true,
                    keyId,
                    envelope.toBase64(),
                    "Successfully wrapped key."
            );
            return new Result(KeyServiceError.SUCCESS, response);

        } catch (IllegalBlockSizeException ex) {
            Response response = new ErrorResponse(
                    false,
                    "Provided key has an incorrect block size."
            );
            return new Result(KeyServiceError.INVALID_KEY, response);
        } catch (InvalidKeyException ex) {
            Response response = new ErrorResponse(
                    false,
                    "Provided key is invalid."
            );
            return new Result(KeyServiceError.INVALID_KEY, response);
        }
    }

    public Result unwrap(String base64Envelope, String keyId) {
        if (base64Envelope == null || base64Envelope.isBlank()) {
            Response response = new ErrorResponse(
                    false,
                    "Provided key cannot be empty."
            );
            return new Result(KeyServiceError.INVALID_ENVELOPE, response);
        }

        Envelope envelope;
        try {
            envelope = new Envelope(base64Envelope);
        } catch (IllegalArgumentException ex) {
            Response response = new ErrorResponse(
                    false,
                    ex.getMessage()
            );
            return new Result(KeyServiceError.INVALID_ENVELOPE, response);
        }

        Kek kek = kekManager.get(envelope.getKekVersion());
        if (kek == null) {
            Response response = new ErrorResponse(
                    false,
                    "Couldn't find a provided KEK version."
            );
            return new Result(KeyServiceError.KEY_NOT_FOUND, response);
        }

        Cipher wrapper;
        try {
            wrapper = Cipher.getInstance("AES/KWP/NoPadding");
            wrapper.init(Cipher.UNWRAP_MODE, kek);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException ex) {
            return serverError(ex);
        }

        try {
            Key key = wrapper.unwrap(
                    envelope.getWrapped(),
                    envelope.getAlgorithm(),
                    Cipher.SECRET_KEY
            );
            Dek unwrappedKey = new Dek(key.getEncoded());

            Response response = new UnwrapServiceResponse(
                    true,
                    keyId,
                    unwrappedKey.toBase64(),
                    "Successfully unwrapped key."
            );
            return new Result(KeyServiceError.SUCCESS, response);

        } catch (InvalidKeyException ex) {
            Response response = new ErrorResponse(
                    false,
                    "Provided key is invalid."
            );
            return new Result(KeyServiceError.INVALID_ENVELOPE, response);
        } catch (NoSuchAlgorithmException ex) { return serverError(ex); }
    }

    public Result rewrap(String base64Envelope, String keyId) {
        Result unwrapResult = unwrap(base64Envelope, keyId);
        if (!(unwrapResult.response() instanceof UnwrapServiceResponse unwrapResponse)) return unwrapResult;

        Envelope inputEnvelope;
        try {
            inputEnvelope = new Envelope(base64Envelope);
        } catch (IllegalArgumentException ex) {
            Response response = new ErrorResponse(
                    false,
                    ex.getMessage()
            );
            return new Result(KeyServiceError.INVALID_ENVELOPE, response);
        }

        Kek kek = null;
        try {
            if (kekManager.isNewest(inputEnvelope.getKekVersion())) kek = kekManager.createNewKek();
            else {
                for (int i = 1; i <= 3; i++) {
                    kek = kekManager.get(inputEnvelope.getKekVersion() + i);
                    if (kek != null) break;
                }
                Debug.log("Lots of empty holes between keys, not necessarily bad but worth looking into.");

                if (kek == null) kek = kekManager.getNewest();
            }
        } catch (IOException | GeneralSecurityException ex) {
            Debug.log("KEK creation failed during rewrap: " + ex);

            Response response = new ErrorResponse(
                    false,
                    "Could not create a new KEK."
            );
            return new Result(KeyServiceError.STORAGE_ERROR, response);
        }
        Dek unwrapped;
        try {
            unwrapped = new Dek(unwrapResponse.unwrappedKeyBase64());
        } catch (IllegalArgumentException ex) { return serverError(ex); }

        Cipher wrapper;
        try {
            wrapper = Cipher.getInstance("AES/KWP/NoPadding");
            wrapper.init(Cipher.WRAP_MODE, kek);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException ex) { return serverError(ex); }

        try {
            byte[] wrapped = wrapper.wrap(unwrapped);

            Envelope envelope = new Envelope(Envelope.AES_ALGORITHM, kek.getVersion(), wrapped);

            Response response = new RewrapServiceResponse(
                    true,
                    keyId,
                    envelope.toBase64(),
                    "Successfully rewrapped the provided key."
            );
            return new Result(KeyServiceError.SUCCESS, response);
        } catch (InvalidKeyException | IllegalBlockSizeException ex) { return serverError(ex); }
    }

    private Result serverError(Exception ex) {
        Debug.log("Exception in KeyService: " + ex);

        Response response = new ErrorResponse(
                false,
                "Internal Server Error"
        );
        return new Result(KeyServiceError.INTERNAL, response);
    }
}
