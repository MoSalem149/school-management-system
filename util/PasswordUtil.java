package util;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

// PasswordUtil: utility methods for password hashing and verification
public class PasswordUtil {
    private static final SecureRandom RNG = new SecureRandom();
    private static final int DEFAULT_SALT_BYTES = 16;
    private static final int ITERATIONS = 10000;

    // Generate a random salt for password hashing
    public static String generateSalt() {
        byte[] salt = new byte[DEFAULT_SALT_BYTES];
        RNG.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    // Hash a password with the given salt using SHA-256 and multiple iterations
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] combined = (salt + password).getBytes(StandardCharsets.UTF_8);
            byte[] hash = combined;
            for (int i = 0; i < ITERATIONS; i++) {
                md.update(hash);
                hash = md.digest();
            }
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to hash password", e);
        }
    }

    // Verify a password against the expected hash and salt
    public static boolean verifyPassword(String password, String salt, String expectedHash) {
        String h = hashPassword(password, salt);
        return h.equals(expectedHash);
    }
}