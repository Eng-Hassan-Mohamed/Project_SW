package services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing and verification using PBKDF2-HMAC-SHA256 with per-user 16-byte salt,
 * plus legacy SHA2-256 verification for pre-existing seeded accounts.
 */
public final class PasswordHasher {

    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256; // 32 bytes (fits VARBINARY(32))
    private static final int ITERATIONS = 65536;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {}

    public static final class HashedPassword {
        public final byte[] hash;
        public final byte[] salt;

        public HashedPassword(byte[] hash, byte[] salt) {
            this.hash = hash;
            this.salt = salt;
        }
    }

    public static HashedPassword hash(String rawPassword) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(rawPassword, salt);
        return new HashedPassword(hash, salt);
    }

    public static boolean verify(String rawPassword, byte[] storedHash, byte[] storedSalt) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        if (storedSalt == null || storedSalt.length == 0) {
            // Legacy SHA2-256 hash produced by SQL Server HASHBYTES('SHA2_256', CAST(... AS VARCHAR(100)))
            byte[] candidate = sha256(rawPassword);
            return MessageDigest.isEqual(candidate, storedHash);
        }
        byte[] candidate = pbkdf2(rawPassword, storedSalt);
        return MessageDigest.isEqual(candidate, storedHash);
    }

    public static String generateTempPassword(int length) {
        final String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        final String lower = "abcdefghijkmnopqrstuvwxyz";
        final String digits = "23456789";
        final String all = upper + lower + digits + "!@#$";
        int len = Math.max(length, 10);
        StringBuilder sb = new StringBuilder(len);
        sb.append(upper.charAt(RANDOM.nextInt(upper.length())));
        sb.append(lower.charAt(RANDOM.nextInt(lower.length())));
        sb.append(digits.charAt(RANDOM.nextInt(digits.length())));
        for (int i = 3; i < len; i++) {
            sb.append(all.charAt(RANDOM.nextInt(all.length())));
        }
        return sb.toString();
    }

    private static byte[] pbkdf2(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, HASH_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("Password hashing unavailable: " + e.getMessage(), e);
        }
    }

    private static byte[] sha256(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(password.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 unavailable: " + e.getMessage(), e);
        }
    }
}
