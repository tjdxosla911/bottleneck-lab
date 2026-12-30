package dev.m3.lab.visit.domain;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** A stored password: PBKDF2-HMAC-SHA256 with a random salt. Only salt and hash are kept, never the password. */
public record PasswordHash(String salt, String hash, int iterations) {

    public static final int MIN_LENGTH = 10;
    static final int ITERATIONS = 210_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static PasswordHash of(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return new PasswordHash(b64(salt), b64(derive(password, salt, ITERATIONS)), ITERATIONS);
    }

    public boolean matches(String password) {
        byte[] expected = Base64.getDecoder().decode(hash);
        return MessageDigest.isEqual(expected, derive(password, Base64.getDecoder().decode(salt), iterations));
    }

    /** Null when the new password is acceptable, otherwise why not. */
    public static String weakness(String password) {
        if (password == null || password.length() < MIN_LENGTH) return "새 비밀번호는 " + MIN_LENGTH + "자 이상이어야 합니다";
        if (password.isBlank() || password.strip().length() != password.length()) return "앞뒤 공백은 쓸 수 없습니다";
        return null;
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String b64(byte[] b) {
        return Base64.getEncoder().encodeToString(b);
    }
}
