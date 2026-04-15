package utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public class PasswordUtils {
    public static String generateSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(Base64.getDecoder().decode(salt));
            return Base64.getEncoder().encodeToString(md.digest(password.getBytes()));
        } catch (NoSuchAlgorithmException e) { throw new RuntimeException(e); }
    }

    public static String createStorableHash(String password) {
        String salt = generateSalt();
        return salt + ":" + hashPassword(password, salt);
    }

    public static boolean verifyPassword(String password, String storedHash) {
        String[] parts = storedHash.split(":");
        if (parts.length != 2) return false;
        return hashPassword(password, parts[0]).equals(parts[1]);
    }

    public static ValidationResult validatePassword(String password) {
        if (password == null || password.length() < 8)
            return new ValidationResult(false, "Password must be at least 8 characters.");
        if (!password.matches(".*[A-Z].*"))
            return new ValidationResult(false, "Password needs at least one uppercase letter.");
        if (!password.matches(".*[0-9].*"))
            return new ValidationResult(false, "Password needs at least one number.");
        return new ValidationResult(true, "OK");
    }

    public record ValidationResult(boolean valid, String message) {}
}
