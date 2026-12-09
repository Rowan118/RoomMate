package com.roommate.Services;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;

/**
 * Single place where password storage rules live.
 */
public class PasswordService {

    private final int HASH_ITERATIONS = 3;
    private final int MEMORY_SIZE_KIB = 65536;
    private final int HASHING_THREADS = 2;

    private final Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);

    /** Returns the value to store in the database for a new password. */
    /**
     * Create a hash from a raw password.
     * @param rawPassword The password to create a hash from.
     * @return The hash to be used for authentication.
     */
    public String hash(String rawPassword) {
        // Passing in a String right away is deprecated. Here, it's converted into a char array.
        char[] rawPasswordArray = rawPassword.toCharArray();
        String hash = argon2.hash(HASH_ITERATIONS,
            MEMORY_SIZE_KIB,
            HASHING_THREADS,
            rawPasswordArray);

        return hash;
    }

    /**
     * Verify if a password hash matches with a stored hash.
     * @param rawPassword The challenge raw password which (for example could come from) user input from the login screen.
     * @param storedHash The hash that is already stored within the database.
     * @return True if they match.
     */
    public boolean verify(String rawPassword, String storedHash) {
        boolean result = argon2.verify(storedHash, rawPassword.toCharArray());
        return result;
    }

        /**
     * Check a new password against the account rules.
     * Used by every endpoint that creates an account.
     * @param password The raw password to check (may be null).
     * @return A message describing the first problem found, or null if the password is acceptable.
     */
    public static String validatePassword(String password) {
        if (password == null || password.length() < 10) {
            return "Password must be at least 10 characters long";
        }
        if (password.equals("Securepassword3")) {
            return "Using the example as your password is not allowed";
        }
        if (!password.matches(".*[a-z].*")) {
            return "Password must contain at least one lowercase letter";
        }
        if (!password.matches(".*[A-Z].*")) {
            return "Password must contain at least one capital letter";
        }
        if (!password.matches(".*[0-9].*")) {
            return "Password must contain at least one number";
        }
        return null;
    }
}
