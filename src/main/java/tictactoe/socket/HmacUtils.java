package tictactoe.socket;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Properties;

/**
 * HMAC-SHA256 signing/verification for board messages.
 *
 * The server holds a secret key (loaded from config.properties).
 * Each response includes an HMAC tag covering (boardCSV + "|" + nonce + "|" + deadline).
 * Clients echo the tag back — they never need to compute it.
 */
public final class HmacUtils {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String CONFIG_FILE = "config.properties";
    private static final String HMAC_KEY_PROP = "HMAC_KEY";

    private static final byte[] SECRET_KEY = loadKey();

    private HmacUtils() {
        // utility class
    }

    private static byte[] loadKey() {
        Properties props = new Properties();
        try (InputStream is = HmacUtils.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (is == null) {
                throw new IllegalStateException("Missing " + CONFIG_FILE + " on classpath");
            }
            props.load(is);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + CONFIG_FILE, e);
        }
        String keyB64 = props.getProperty(HMAC_KEY_PROP);
        if (keyB64 == null || keyB64.isBlank()) {
            throw new IllegalStateException(HMAC_KEY_PROP + " not set in " + CONFIG_FILE);
        }
        return Base64.getDecoder().decode(keyB64);
    }

    /**
     * Compute HMAC-SHA256 over boardCSV, nonce, and deadline.
     * Returns Base64-encoded string.
     */
    public static String sign(String boardCsv, String nonce, long deadline) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(SECRET_KEY, ALGORITHM));
            mac.update(boardCsv.getBytes());
            mac.update((byte) '|');
            mac.update(nonce.getBytes());
            mac.update((byte) '|');
            mac.update(String.valueOf(deadline).getBytes());
            return Base64.getEncoder().encodeToString(mac.doFinal());
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("HMAC error", e);
        }
    }

    /**
     * Verify that {@code receivedHmac} matches the computed HMAC for the given inputs.
     */
    public static boolean verify(String boardCsv, String nonce, long deadline, String receivedHmac) {
        if (receivedHmac == null || receivedHmac.isBlank()) return false;
        String expected = sign(boardCsv, nonce, deadline);
        return expected.equals(receivedHmac);
    }
}