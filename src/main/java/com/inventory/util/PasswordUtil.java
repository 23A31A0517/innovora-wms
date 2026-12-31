package com.inventory.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Enterprise password hashing utility using BCrypt.
 * Supports transparent verification and upgrade of legacy plaintext passwords.
 */
public class PasswordUtil {

    private static final int BCRYPT_ROUNDS = 12;

    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) {
            throw new IllegalArgumentException("Password cannot be null");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_ROUNDS));
    }

    public static boolean checkPassword(String plainPassword, String storedPassword) {
        if (plainPassword == null || storedPassword == null) {
            return false;
        }

        if (isBCrypt(storedPassword)) {
            try {
                return BCrypt.checkpw(plainPassword, storedPassword);
            } catch (Exception e) {
                return false;
            }
        }

        // Backward compatibility for legacy plaintext passwords
        return plainPassword.equals(storedPassword);
    }

    public static boolean isBCrypt(String password) {
        if (password == null) {
            return false;
        }
        return password.startsWith("$2a$") ||
               password.startsWith("$2b$") ||
               password.startsWith("$2y$");
    }
}
