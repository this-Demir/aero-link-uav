package aero.view.security;

import aero.view.util.EnvLoader;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * AES-128 Encryption engine using keys from environment variables.
 */
public class CryptoEngine {
    private static final String ALGORITHM = "AES";

    /**
     * Fetches the key from environment loader.
     */
    private static byte[] getSecretKey() {
        String key = EnvLoader.get("AES_SECRET_KEY");
        if (key == null || key.length() != 16) {
            throw new IllegalStateException("AES_SECRET_KEY must be exactly 16 characters long!");
        }
        return key.getBytes(StandardCharsets.UTF_8);
    }

    public static String encrypt(String data) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        SecretKeySpec keySpec = new SecretKeySpec(getSecretKey(), ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    public static String decrypt(String encryptedData) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        SecretKeySpec keySpec = new SecretKeySpec(getSecretKey(), ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        return new String(cipher.doFinal(decoded), StandardCharsets.UTF_8);
    }
}