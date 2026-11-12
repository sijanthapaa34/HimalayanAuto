package com.HimalayanAuto.CFMoto.security;

import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * THE single JWT implementation for the whole application (jjwt 0.12.x API).
 *
 * Token layout:
 *   subject   = user UUID (matches User.id everywhere in the app)
 *   issuer    = ${jwt.issuer:himalayanauto-cfmoto}
 *   audience  = ${jwt.audience:himalayanauto-api}
 *   jti       = random UUID (unique token id; revocation lists can key on it)
 *   claims    = email, token_type ('access' | 'refresh'), roles (csv)
 *   signed    = HS256, Base64 ${jwt.secret}
 *
 * Hardening in this version:
 *  - Secret validated at STARTUP: must be valid Base64 and decode to >= 32
 *    bytes (256-bit, the HS256 minimum). A weak/absent secret kills the boot
 *    instead of silently signing with 16 bytes.
 *  - issuer + audience are EMBEDDED and REQUIRED on every parse — tokens from
 *    another environment/issuer can never be replayed here (cross-env token
 *    confusion), even with an identical signing key.
 *  - jti claim for traceability and future server-side denylists.
 *  - 60s clock skew tolerance — avoids login failures when app and DB/proxy
 *    clocks drift a few seconds (NTP not guaranteed on every host).
 *  - TTLs are 'long' (int would overflow for large values) with safe defaults:
 *    access 15 min, refresh 7 days.
 *
 * Config (application.yml):
 *   jwt:
 *     secret: ${JWT_SECRET}            # openssl rand -base64 48
 *     expiration: 900000               # access, ms (15 min)
 *     refresh-expiration: 604800000    # refresh, ms (7 days)
 *     issuer: himalayanauto-cfmoto
 *     audience: himalayanauto-api
 */
@Service
public class JwtService {

    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private static final String CLAIM_TOKEN_TYPE = "token_type";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLES = "roles";
    private static final long CLOCK_SKEW_SECONDS = 60;

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration:900000}")
    private long accessExpirationMs;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpirationMs;

    @Value("${jwt.issuer:himalayanauto-cfmoto}")
    private String issuer;

    @Value("${jwt.audience:himalayanauto-api}")
    private String audience;

    /** Fail fast on boot if the signing key is unusable (point 4/27). */
    @PostConstruct
    void validateSecret() {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secretKey);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "jwt.secret is not valid Base64. Generate one with: openssl rand -base64 48");
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "jwt.secret must decode to at least 32 bytes (256-bit HS256 minimum); got "
                            + keyBytes.length + " bytes. Generate one with: openssl rand -base64 48");
        }
        if (accessExpirationMs <= 0 || refreshExpirationMs <= 0) {
            throw new IllegalStateException("jwt.expiration / jwt.refresh-expiration must be positive");
        }
        if (refreshExpirationMs < accessExpirationMs) {
            throw new IllegalStateException("jwt.refresh-expiration must be >= jwt.expiration");
        }
    }

    // ---- Issuing ----

    public String generateAccessToken(UserPrincipal principal) {
        return buildToken(principal, TYPE_ACCESS, accessExpirationMs);
    }

    public String generateRefreshToken(UserPrincipal principal) {
        return buildToken(principal, TYPE_REFRESH, refreshExpirationMs);
    }

    private String buildToken(UserPrincipal principal, String type, long ttlMs) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttlMs);

        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_EMAIL, principal.getUsername());
        claims.put(CLAIM_TOKEN_TYPE, type);
        claims.put(CLAIM_ROLES, principal.getAuthorities().stream()
                .map(Object::toString)
                .collect(Collectors.joining(",")));

        return Jwts.builder()
                .claims(claims)
                .subject(principal.getId().toString())
                .id(UUID.randomUUID().toString())          // jti
                .issuer(issuer)
                .audience().add(audience).and()
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    // ---- Verification / extraction ----

    /** False for expired, tampered, malformed or wrongly-signed tokens. Never throws. */
    public boolean isTokenValid(String token) {
        try {
            extractAllClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String getTokenType(String token) {
        return extractAllClaims(token).get(CLAIM_TOKEN_TYPE, String.class);
    }

    /** User UUID from the subject claim. */
    public UUID getUserIdFromToken(String token) {
        String subject = extractAllClaims(token).getSubject();
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException e) {
            throw new JwtException("Token subject is not a UUID: " + subject);
        }
    }

    public String getEmailFromToken(String token) {
        return extractAllClaims(token).get(CLAIM_EMAIL, String.class);
    }

    public String getRolesFromToken(String token) {
        return extractAllClaims(token).get(CLAIM_ROLES, String.class);
    }

    public String getTokenId(String token) {
        return extractAllClaims(token).getId();
    }

    public Instant getIssuedAt(String token) {
        Date issuedAt = extractAllClaims(token).getIssuedAt();
        return issuedAt == null ? null : issuedAt.toInstant();
    }

    public Date extractExpiration(String token) {
        return extractAllClaims(token).getExpiration();
    }

    /** Ms remaining until expiry (useful for refresh-cookie Max-Age). */
    public long getExpirationTimeInMillis(String token) {
        return extractExpiration(token).getTime() - System.currentTimeMillis();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .clockSkewSeconds(CLOCK_SKEW_SECONDS)
                .requireIssuer(issuer)
                .requireAudience(audience)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
