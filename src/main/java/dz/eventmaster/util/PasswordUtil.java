package dz.eventmaster.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Password rules and comparison. Passwords are stored as plain text in the
 * users.password column (acceptable for this educational project only).
 */
public final class PasswordUtil {

    public static final int MIN_LENGTH = 8;

    private PasswordUtil() {
    }

    /** True when the typed password equals the stored one. */
    public static boolean matches(String typed, String stored) {
        if (typed == null || stored == null) {
            return false;
        }
        return MessageDigest.isEqual(
            typed.getBytes(StandardCharsets.UTF_8),
            stored.getBytes(StandardCharsets.UTF_8));
    }
}
