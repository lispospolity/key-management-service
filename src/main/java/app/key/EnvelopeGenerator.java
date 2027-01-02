package app.key;

import javax.crypto.Cipher;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

public class EnvelopeGenerator {
    private final static SecureRandom secureRandom = new SecureRandom();

    public static Envelope generate(Kek kek) throws GeneralSecurityException {
        Dek dek = new Dek(randomBytes());

        try {
            Cipher cipher = Cipher.getInstance("AES/KWP/NoPadding");
            cipher.init(Cipher.WRAP_MODE, kek);
            byte[] wrappedDekBytes = cipher.wrap(dek);

            return new Envelope(Envelope.AES_ALGORITHM, kek.getVersion(), wrappedDekBytes);
        } catch (GeneralSecurityException ex) {
            throw new GeneralSecurityException("Failed to generate envelope.", ex);
        }

    }

    private static byte[] randomBytes() {
        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);
        return bytes;
    }
}
