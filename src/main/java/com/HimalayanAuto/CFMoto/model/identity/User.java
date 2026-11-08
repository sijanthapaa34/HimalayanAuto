package com.HimalayanAuto.CFMoto.model.identity;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.RoleSlug;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Staff user account. NEVER exposed on the public website.
 *
 * Security rules:
 *  - Password stored as argon2id hash (never plain text, never SHA-*).
 *  - Failed login attempts tracked; lockout after 5 attempts in 15 min.
 *  - isActive=false soft-disables the account without losing audit history.
 *  - lastLoginAt updated on each successful login.
 *  - ADDED (auth hardening): tokensRevokedAt — sessions issued BEFORE this
 *    instant are rejected by JwtAuthenticationFilter. Set by logout,
 *    password change, refresh-token reuse detection and deactivation;
 *    cleared on the next successful login.
 *
 * Public-facing customers do NOT have a User account in MVP — they
 * interact through inquiries, test rides, and walk-in. A customer
 * portal (Phase 3) would introduce a separate CustomerAuth entity.
 */
@Entity
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(name = "uk_users_email", columnNames = "email")
})
@Getter
@Setter
public class User extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String email;

    /** argon2id hash. Never expose in API responses. */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "phone", length = 20)
    private String phone;

    /** Optional. Required only for OWNER and ACCOUNTANT roles. */
    @Column(name = "mfa_secret", length = 64)
    private String mfaSecret;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "failed_login_count", nullable = false)
    private Integer failedLoginCount = 0;

    @Column(name = "locked_until", columnDefinition = "TIMESTAMPTZ")
    private Instant lockedUntil;

    @Column(name = "last_login_at", columnDefinition = "TIMESTAMPTZ")
    private Instant lastLoginAt;

    /**
     * ADDED (auth hardening). Null = tokens may be used freely.
     * Non-null = any access token issued BEFORE this instant is rejected.
     * Lets logout / password change / deactivation kill live sessions
     * immediately without a token denylist service.
     */
    @Column(name = "tokens_revoked_at", columnDefinition = "TIMESTAMPTZ")
    private Instant tokensRevokedAt;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    /**
     * Convenience: does this user have any of the built-in role slugs?
     * For fine-grained permission checks, use hasPermission(code) instead.
     */
    @Transient
    public boolean hasRole(RoleSlug slug) {
        return roles.stream().anyMatch(r -> slug == r.getSlug());
    }
}
