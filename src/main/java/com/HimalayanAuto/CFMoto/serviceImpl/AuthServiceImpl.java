package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.auth.AuthDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.mapper.UserMapper;
import com.HimalayanAuto.CFMoto.model.identity.RefreshToken;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.repository.identity.RefreshTokenRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.security.JwtService;
import com.HimalayanAuto.CFMoto.security.LoginRateLimiter;
import com.HimalayanAuto.CFMoto.security.PasswordPolicy;
import com.HimalayanAuto.CFMoto.service.AuthService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

/**
 * Authentication service implementation.
 *
 * Handles login (rate limiting + lockout), JWT generation, refresh-token
 * rotation with reuse detection, logout (server-side revocation) and
 * password change (forces re-login everywhere).
 *
 * ANTI-ENUMERATION (uniform errors): unknown email, wrong password,
 * disabled account and locked account ALL return BadCredentialsException
 * ("Invalid email or password"). The exact reason goes to the log and the
 * audit table only — responses never reveal which accounts exist or their
 * state.
 *
 * LOCKOUT (race-safe): failedLoginCount is incremented with an atomic
 * UPDATE ... SET x = x + 1 (not read-modify-write on the entity), so
 * concurrent parallel attempts cannot lose increments. The lock itself is
 * applied by a second conditional UPDATE. Persistent across restarts;
 * the LoginRateLimiter is the additional short-window flood brake.
 *
 * REFRESH ROTATION: every refresh token is registered server-side
 * (RefreshToken row, SHA-256 hash only). Presenting a token that was
 * already rotated/revoked is treated as theft: ALL of that user's tokens
 * (refresh + access via tokensRevokedAt) are revoked immediately.
 *
 * ACCESS REVOCATION: User.tokensRevokedAt is checked by the filter against
 * the token's issuedAt — logout, password change, reuse detection and
 * deactivation kill live access tokens on their very next request without
 * any external denylist.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final AuthenticationManager authenticationManager;
    private final MyUserDetailsServiceImpl userDetailsService;
    private final UserMapper userMapper;
    private final LoginRateLimiter loginRateLimiter;
    private final AuthAuditLogger audit;

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ login

    @Override
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request, String ip, String userAgent) {
        String email = normalizeEmail(request.email());

        // Flood brake (per ip+email). Distinct error is fine here — it
        // reveals nothing about any account.
        loginRateLimiter.checkAllowed(ip, email);

        User user = userRepository.findByEmailAndDeletedAtIsNull(email).orElse(null);

        // Pre-checks BEFORE password verification. Uniform public error,
        // precise server-side detail.
        if (user != null) {
            if (!Boolean.TRUE.equals(user.getIsActive())) {
                log.warn("Login attempt on disabled account: {} from {}", user.getEmail(), ip);
                audit.authEvent(user.getId(), "auth.account_disabled", "Login attempt on disabled account", ip, userAgent);
                throw new BadCredentialsException("Invalid email or password");
            }
            if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
                log.warn("Login attempt on locked account: {} until {}", user.getEmail(), user.getLockedUntil());
                audit.authEvent(user.getId(), "auth.login_locked", "Login attempt while locked until " + user.getLockedUntil(), ip, userAgent);
                throw new BadCredentialsException("Invalid email or password");
            }
        }

        loginRateLimiter.record(ip, email);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password())
            );
        } catch (BadCredentialsException e) {
            if (user != null) {
                registerFailedLogin(user, ip, userAgent);
            } else {
                audit.authEvent(null, "auth.login_failed", "Unknown email: " + email, ip, userAgent);
            }
            throw new BadCredentialsException("Invalid email or password");
        }

        if (user == null) {
            // Unknown email — authenticate() above already rejected it.
            throw new BadCredentialsException("Invalid email or password");
        }

        // Success: reset lockout state atomically, clear any previous token
        // revocation (otherwise the freshly issued tokens would be dead),
        // stamp lastLoginAt — then refresh the managed entity for mapping.
        em.createQuery("""
                UPDATE User u SET u.failedLoginCount = 0, u.lockedUntil = NULL,
                       u.lastLoginAt = :now, u.tokensRevokedAt = NULL
                WHERE u.id = :id
                """)
                .setParameter("now", Instant.now())
                .setParameter("id", user.getId())
                .executeUpdate();
        em.refresh(user);

        audit.authEvent(user.getId(), "auth.login", "Login successful", ip, userAgent);

        return issueTokenPair(user, ip, userAgent);
    }

    /**
     * Atomic failure counting — safe under concurrent logins (point 10):
     * the increment is a single UPDATE, the lock a conditional UPDATE, so
     * two parallel 5th attempts cannot both extend the lock indefinitely.
     */
    private void registerFailedLogin(User user, String ip, String userAgent) {
        em.createQuery("UPDATE User u SET u.failedLoginCount = u.failedLoginCount + 1 WHERE u.id = :id")
                .setParameter("id", user.getId())
                .executeUpdate();

        Instant lockUntil = Instant.now().plus(LOCK_MINUTES, ChronoUnit.MINUTES);
        int locked = em.createQuery(
                        "UPDATE User u SET u.lockedUntil = :until, u.failedLoginCount = 0 " +
                        "WHERE u.id = :id AND u.failedLoginCount >= :max")
                .setParameter("until", lockUntil)
                .setParameter("id", user.getId())
                .setParameter("max", MAX_FAILED_ATTEMPTS)
                .executeUpdate();

        if (locked > 0) {
            log.warn("Account locked for {} minutes after {} failed attempts: {}",
                    LOCK_MINUTES, MAX_FAILED_ATTEMPTS, user.getEmail());
            audit.authEvent(user.getId(), "auth.login_locked",
                    "Account locked for " + LOCK_MINUTES + " minutes after " + MAX_FAILED_ATTEMPTS + " failures",
                    ip, userAgent);
        } else {
            audit.authEvent(user.getId(), "auth.login_failed", "Invalid credentials", ip, userAgent);
        }
    }

    // ---------------------------------------------------------------- refresh

    @Override
    public AuthDtos.LoginResponse refresh(AuthDtos.RefreshRequest request) {
        String refreshToken = request.refreshToken();

        if (!jwtService.isTokenValid(refreshToken)
                || !JwtService.TYPE_REFRESH.equals(jwtService.getTokenType(refreshToken))) {
            throw new BusinessException("INVALID_REFRESH_TOKEN", "Invalid or expired refresh token");
        }

        String tokenHash = sha256(refreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException("INVALID_REFRESH_TOKEN",
                        "Invalid or expired refresh token"));

        UUID userId = jwtService.getUserIdFromToken(refreshToken);

        // REUSE DETECTION: a rotated/revoked token presented again = theft.
        // Nuke the whole session family immediately.
        if (stored.getRevokedAt() != null) {
            log.warn("Refresh token REUSE detected for user {} - revoking all sessions", userId);
            revokeAllSessions(userId);
            audit.authEvent(userId, "auth.refresh_reuse",
                    "Revoked refresh token presented - all sessions terminated", null, null);
            throw new BusinessException("INVALID_REFRESH_TOKEN",
                    "Invalid or expired refresh token");
        }

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevokedAt(Instant.now());
            refreshTokenRepository.save(stored);
            throw new BusinessException("INVALID_REFRESH_TOKEN", "Invalid or expired refresh token");
        }

        // Refresh must not work for inactive, locked or deleted accounts (point 14).
        User user = userRepository.findById(userId)
                .filter(u -> u.getDeletedAt() == null && Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> new BusinessException("INVALID_REFRESH_TOKEN",
                        "Invalid or expired refresh token"));

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new BusinessException("ACCOUNT_LOCKED", "Account is locked. Try again after "
                    + user.getLockedUntil());
        }

        // Rotate: kill the presented token, mark the chain, issue a fresh pair.
        String newRefreshToken = jwtService.generateRefreshToken(new UserPrincipal(user));
        String newHash = sha256(newRefreshToken);

        stored.setRevokedAt(Instant.now());
        stored.setReplacedByTokenHash(newHash);
        refreshTokenRepository.save(stored);

        RefreshToken next = new RefreshToken();
        next.setUserId(userId);
        next.setTokenHash(newHash);
        next.setExpiresAt(Instant.now().plusMillis(jwtService.getExpirationTimeInMillis(newRefreshToken)));
        next.setCreatedByIp(stored.getCreatedByIp());
        next.setCreatedByUserAgent(stored.getCreatedByUserAgent());
        refreshTokenRepository.save(next);

        audit.authEvent(userId, "auth.token_refreshed", "Access token refreshed (rotated)", null, null);

        UserPrincipal principal = new UserPrincipal(user);
        return new AuthDtos.LoginResponse(
                jwtService.generateAccessToken(principal),
                newRefreshToken,
                userMapper.toAuthResponse(user)
        );
    }

    // ---------------------------------------------------------------- logout

    @Override
    public void logout(String accessToken) {
        UUID userId;
        try {
            userId = jwtService.getUserIdFromToken(accessToken);
        } catch (Exception e) {
            // Expired/garbage token — nothing to revoke server-side.
            log.info("Logout with unusable token ignored");
            return;
        }
        revokeAllSessions(userId);
        audit.authEvent(userId, "auth.logout", "User logged out; all sessions revoked", null, null);
        log.info("Logout: all sessions revoked for user {}", userId);
    }

    // ------------------------------------------------------------ current user

    @Override
    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found"));
        return userMapper.toAuthResponse(user);
    }

    // ---------------------------------------------------------- password change

    @Override
    public void changePassword(AuthDtos.ChangePasswordRequest request, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }
        passwordPolicy.validate(request.newPassword(), user.getEmail());

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // Force re-login everywhere: refresh tokens revoked + access tokens
        // die via tokensRevokedAt the moment this transaction commits.
        revokeAllSessions(user.getId());
        audit.authEvent(user.getId(), "auth.password_changed", "Password changed; all sessions revoked", null, null);
        log.info("Password changed for user: {}", user.getEmail());
    }

    // ---------------------------------------------------------------- helpers

    /** Issue access+refresh pair and REGISTER the refresh token server-side. */
    private AuthDtos.LoginResponse issueTokenPair(User user, String ip, String userAgent) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal);

        RefreshToken row = new RefreshToken();
        row.setUserId(user.getId());
        row.setTokenHash(sha256(refreshToken));
        row.setExpiresAt(Instant.now().plusMillis(jwtService.getExpirationTimeInMillis(refreshToken)));
        row.setCreatedByIp(truncate(ip, 45));
        row.setCreatedByUserAgent(truncate(userAgent, 255));
        refreshTokenRepository.save(row);

        return new AuthDtos.LoginResponse(accessToken, refreshToken, userMapper.toAuthResponse(user));
    }

    /** Revoke every refresh token of the user AND kill outstanding access tokens. */
    private void revokeAllSessions(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId, Instant.now());
        em.createQuery("UPDATE User u SET u.tokensRevokedAt = :now WHERE u.id = :id AND u.deletedAt IS NULL")
                .setParameter("now", Instant.now())
                .setParameter("id", userId)
                .executeUpdate();
    }

    /** SHA-256 hex of the raw token — stored instead of the token itself. */
    private String sha256(String raw) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** Emails are stored and compared lower-case, trimmed (point 19). */
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
