package pos.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/** Salted SHA-256 password hashing, format "salt:hash" (same as database/migrate.py). */
public final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();

    public String hash(String password) {
        byte[] saltBytes = new byte[8];
        RANDOM.nextBytes(saltBytes);
        String salt = HexFormat.of().formatHex(saltBytes);
        return salt + ":" + sha256(salt + password);
    }

    public boolean matches(String password, String stored) {
        if (password == null || stored == null) return false;
        int split = stored.indexOf(':');
        if (split < 0) return false;
        String salt = stored.substring(0, split);
        return MessageDigest.isEqual(sha256(salt + password).getBytes(StandardCharsets.UTF_8),
                stored.substring(split + 1).getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
