package com.HimalayanAuto.CFMoto.security;

import com.HimalayanAuto.CFMoto.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Password policy for user creation and password changes.
 *
 * Rules (internal dealership staff — length is the primary defense,
 * composition rules guard against the obvious):
 *   - 10..72 characters. 72 is bcrypt's input limit; longer input is
 *     silently truncated by bcrypt, so we reject it explicitly instead.
 *   - at least one upper-case, one lower-case, one digit.
 *   - must NOT contain the email local part ("ram.sharma" in
 *     ram.sharma@x.com) or the whole email — the most common real-world leak.
 *
 * No new dependency (Passay etc. not introduced) — rules are trivial to read here.
 * Hashing stays argon2id/bcrypt in the existing PasswordEncoder bean.
 */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 72;

    public void validate(String rawPassword, String email) {
        if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
            throw new BusinessException("WEAK_PASSWORD",
                    "Password must be at least " + MIN_LENGTH + " characters long");
        }
        if (rawPassword.length() > MAX_LENGTH) {
            throw new BusinessException("WEAK_PASSWORD",
                    "Password must be at most " + MAX_LENGTH + " characters long");
        }
        boolean hasUpper = false, hasLower = false, hasDigit = false;
        for (char c : rawPassword.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }
        if (!(hasUpper && hasLower && hasDigit)) {
            throw new BusinessException("WEAK_PASSWORD",
                    "Password must contain upper-case, lower-case and a digit");
        }
        if (email != null && !email.isBlank()) {
            String e = email.trim().toLowerCase();
            String localPart = e.contains("@") ? e.substring(0, e.indexOf('@')) : e;
            String lower = rawPassword.toLowerCase();
            if (lower.contains(localPart) || lower.contains(e)) {
                throw new BusinessException("WEAK_PASSWORD",
                        "Password must not contain your email address");
            }
        }
    }

    /** bcrypt/argon2 input limit guard used before encoding anywhere. */
    public boolean fitsHashLimit(String rawPassword) {
        return rawPassword != null
                && rawPassword.getBytes(StandardCharsets.UTF_8).length <= MAX_LENGTH;
    }
}
