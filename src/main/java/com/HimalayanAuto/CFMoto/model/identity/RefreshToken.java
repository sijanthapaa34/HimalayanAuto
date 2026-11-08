package com.HimalayanAuto.CFMoto.model.identity;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Server-side refresh token registry — enables ROTATION and REUSE DETECTION.
 *
 * Only a SHA-256 HASH of the refresh token is stored (never the token itself),
 * so a DB leak cannot mint sessions. Lifecycle:
 *
 *   login            → row created (revoked_at NULL)
 *   refresh          → row found by hash:
 *                        active    → rotate: revoked_at = now,
 *                                    replaced_by = new token's hash, new row
 *                        revoked   → REUSE DETECTED (stolen token or replay):
 *                                    revoke ALL of the user's refresh tokens,
 *                                    set User.tokensRevokedAt (kills access
 *                                    tokens too), audit 'auth.refresh_reuse'
 *   logout / password change / deactivate → all rows revoked
 *
 * The DB row expiresAt is authoritative; the JWT exp is only a backstop.
 * Rows are retained (not deleted) for audit; a nightly job can purge rows
 * older than 90 days.
 */
@Entity
@Table(name = "refresh_tokens", uniqueConstraints = {
    @UniqueConstraint(name = "uk_refresh_tokens_token_hash", columnNames = "token_hash")
}, indexes = {
    @Index(name = "idx_refresh_tokens_user", columnList = "user_id"),
    @Index(name = "idx_refresh_tokens_expires", columnList = "expires_at")
})
@Getter
@Setter
public class RefreshToken extends BaseEntity {

    /** Owning user. No JPA FK by model convention — UUID logical reference. */
    @Column(name = "user_id", nullable = false, columnDefinition = "UUID")
    private UUID userId;

    /** SHA-256 hex of the raw refresh token. UK. Raw token is never stored. */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /** Authoritative expiry (matches the JWT exp claim). */
    @Column(name = "expires_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant expiresAt;

    /** NULL = active. Set on rotation, logout, password change, reuse detection. */
    @Column(name = "revoked_at", columnDefinition = "TIMESTAMPTZ")
    private Instant revokedAt;

    /** Rotation chain: hash of the token that replaced this one. */
    @Column(name = "replaced_by_token_hash", length = 64)
    private String replacedByTokenHash;

    /** Where the token was issued from (audit context for reuse investigations). */
    @Column(name = "created_by_ip", length = 45)
    private String createdByIp;

    @Column(name = "created_by_user_agent", length = 255)
    private String createdByUserAgent;
}
