package com.HimalayanAuto.CFMoto.config;

import com.HimalayanAuto.CFMoto.model.common.enums.RoleSlug;
import com.HimalayanAuto.CFMoto.model.identity.Role;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.repository.identity.RoleRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.security.PasswordPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Creates the first OWNER account at startup ("bootstrap admin").
 *
 * WHY NOT UserManagementService.create()? That service requires an
 * authenticated UserPrincipal actor (for the escalation guards and the
 * audit log). At bootstrap no user exists yet — chicken-and-egg. So this
 * runner writes through the repositories directly and creates EXACTLY ONE
 * narrow thing: an active OWNER. It does not accept role ids, cannot be
 * pointed at an existing user, and cannot create anything else.
 *
 * Behavior (ApplicationRunner runs once per startup, after migrations):
 *
 *  - Neither env var set            → no-op (normal for dev / after first boot).
 *                                     If the users table has no rows at all,
 *                                     a WARN reminds you that nobody can log in.
 *  - Only one env var set           → startup FAILS (misconfigured bootstrap).
 *  - Both set, active user with the → INFO "already exists" and skip
 *    email already exists             (idempotent; safe to leave env vars set).
 *  - Both set, email belongs to a   → ERROR log and skip: uk_users_email makes
 *    soft-DELETED user                the email un-reusable. Restore the user or
 *                                     choose another email.
 *  - Both set, email free           → PasswordPolicy check (weak password FAILS
 *                                     startup), BCrypt 72-byte limit enforced,
 *                                     missing system roles are seeded, OWNER
 *                                     account created.
 *  - Two instances start in         → the loser hits uk_users_email, logs INFO
 *    parallel (rolling deploy)        and continues.
 *
 * The password is NEVER logged. The user is created with isActive=true,
 * failedLoginCount=0 and no lockout; lastLoginAt/tokensRevokedAt stay null
 * exactly like a user created through the admin UI.
 *
 * Requires on UserRepository: existsByEmail(String) (from your skeleton),
 * existsByEmailAndDeletedAtIsNull(String) (already used by
 * UserManagementServiceImpl), plus standard count()/save().
 * RoleRepository only uses findAll()/save() — no findBySlug assumed.
 */
@Slf4j
@Configuration
public class DataInitializer {

    /** users.email is @Column(length = 120). */
    private static final int EMAIL_MAX_LENGTH = 120;
    /** users.full_name is @Column(length = 100). */
    private static final int NAME_MAX_LENGTH = 100;
    /**
     * BCrypt (PasswordConfig) only hashes the first 72 BYTES of a password —
     * anything beyond is silently ignored, so a longer "password" gives no
     * extra entropy. Enforce the limit instead of pretending otherwise.
     */
    private static final int BCRYPT_MAX_BYTES = 72;

    @Value("${BOOTSTRAP_ADMIN_EMAIL:}")
    private String bootstrapEmail;

    @Value("${BOOTSTRAP_ADMIN_PASSWORD:}")
    private String bootstrapPassword;

    @Value("${BOOTSTRAP_ADMIN_NAME:System Owner}")
    private String bootstrapName;
    @Bean
    ApplicationRunner initializeAdmin(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy) {

        return args -> {

            Map<RoleSlug, Role> systemRoles = loadOrCreateSystemRoles(roleRepository);

            String email = normalizeOrNull(bootstrapEmail);
            String password = normalizeOrNull(bootstrapPassword);
            String fullName = normalizeOrNull(bootstrapName);

            // ---- Not requested: normal path in dev and after first boot ----
            if (email == null && password == null) {
                if (userRepository.count() == 0) {
                    log.warn("No user accounts exist and BOOTSTRAP_ADMIN_EMAIL / "
                            + "BOOTSTRAP_ADMIN_PASSWORD are not set — nobody will be able "
                            + "to log in. Set both variables and restart once.");
                }
                return;
            }

            // ---- Half-configured bootstrap: fail fast so it is noticed ----
            if (email == null || password == null) {
                throw new IllegalStateException(
                        "Bootstrap admin requested but only one of BOOTSTRAP_ADMIN_EMAIL / "
                                + "BOOTSTRAP_ADMIN_PASSWORD is set. Set both, or neither.");
            }

            final String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            if (!normalizedEmail.contains("@") || normalizedEmail.length() > EMAIL_MAX_LENGTH) {
                throw new IllegalStateException("BOOTSTRAP_ADMIN_EMAIL is not a usable email "
                        + "(must contain '@', max " + EMAIL_MAX_LENGTH + " chars): "
                        + normalizedEmail);
            }
            final String displayName = truncate(
                    (fullName == null || fullName.isBlank()) ? "System Owner" : fullName.trim(),
                    NAME_MAX_LENGTH);

            // ---- Idempotency: is there already an account with this email? ----
            if (userRepository.existsByEmail(normalizedEmail)) {
                if (userRepository.existsByEmailAndDeletedAtIsNull(normalizedEmail)) {
                    log.info("Bootstrap admin {} already exists — skipping "
                            + "(remove the BOOTSTRAP_ADMIN_* variables once done)", normalizedEmail);
                } else {
                    log.error("BOOTSTRAP_ADMIN_EMAIL {} belongs to a soft-deleted user; "
                                    + "uk_users_email does not allow re-creating it. Bootstrap skipped — "
                                    + "restore that user in the database or choose a different email.",
                            normalizedEmail);
                }
                return;
            }

            // ---- Validate the password with the SAME policy as user management.
            //      A weak bootstrap password must not boot: the exception aborts
            //      startup so the operator has to fix it. ----
            passwordPolicy.validate(password, normalizedEmail);
            if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
                throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD is longer than "
                        + BCRYPT_MAX_BYTES + " bytes — BCrypt ignores everything after the "
                        + "72nd byte, so the extra length adds no protection. Use a shorter "
                        + "passphrase.");
            }

            // ---- Role assignment: the new admin gets exactly ONE role: OWNER.
            //      (/api/users/** is OWNER-only in SecurityConfig, and with the
            //      OWNER grant bypass in UserManagementServiceImpl an OWNER can
            //      assign any role afterwards.) ----
            Role ownerRole = systemRoles.get(RoleSlug.OWNER);

            User admin = new User();
            admin.setEmail(normalizedEmail);
            admin.setPasswordHash(passwordEncoder.encode(password));
            admin.setFullName(displayName);
            admin.setIsActive(true);
            admin.setFailedLoginCount(0);
            admin.setRoles(new HashSet<>(Set.of(ownerRole)));

            try {
                userRepository.save(admin);
            } catch (DataIntegrityViolationException e) {
                // A second instance starting in parallel inserted the same email
                // first (uk_users_email). Nothing to do — the account exists.
                log.info("Bootstrap admin {} was created concurrently by another "
                        + "instance — skipping", normalizedEmail);
                return;
            }

            log.info("Bootstrap OWNER account created: email={} fullName={} role=OWNER. "
                    + "Remove the BOOTSTRAP_ADMIN_* variables and change this password "
                    + "after first login.", normalizedEmail, displayName);
        };
    }

    // ------------------------------------------------------------------ helpers

    /** Blank environment variables are treated as unset. */
    private static String envOrNull(String key) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    /**
     * Loads the system roles and creates any that are missing (fresh database).
     * Idempotent: existing rows are left untouched, so a Flyway/data.sql seeder
     * and this method can coexist safely. Adding a new RoleSlug constant
     * requires extending prettyName()/systemRoleDescription() — an unhandled
     * slug throws IllegalArgumentException at bootstrap instead of creating a
     * nameless role (fail fast, never half-configure).
     */
    private static Map<RoleSlug, Role> loadOrCreateSystemRoles(RoleRepository roleRepository) {
        Map<RoleSlug, Role> bySlug = new EnumMap<>(RoleSlug.class);
        for (Role role : roleRepository.findAll()) {
            if (role.getSlug() != null) {
                bySlug.putIfAbsent(role.getSlug(), role);
            }
        }
        for (RoleSlug slug : RoleSlug.values()) {
            if (bySlug.containsKey(slug)) {
                continue;
            }
            Role role = new Role();
            role.setSlug(slug);
            role.setName(prettyName(slug));
            role.setDescription(systemRoleDescription(slug));
            role.setIsSystem(true);
            role = roleRepository.save(role);
            bySlug.put(slug, role);
            log.info("Seeded missing system role: {} (id={})", slug, role.getId());
        }
        return bySlug;
    }

    private static String prettyName(RoleSlug slug) {
        switch (slug) {
            case ADMIN:         return "Admin";
            case SERVICE:       return "Service";
            case SALES:         return "Sales";
            case OWNER:         return "Owner";
            case MANAGER:       return "Manager";
            case SALESPERSON:   return "Salesperson";
            case SERVICEPERSON: return "Serviceperson";
            default: throw new IllegalArgumentException("Unknown role slug: " + slug);
        }
    }

    private static String systemRoleDescription(RoleSlug slug) {
        switch (slug) {
            case ADMIN:
                return "Full administrative access across the system.";
            case SERVICE:
                return "Service and inventory management.";
            case SALES:
                return "Sales and customer management.";
            case OWNER:
                return "Full access; can manage users and roles.";
            case MANAGER:
                return "All operational access except salary and owner-only financials.";
            case SALESPERSON:
                return "Owns inquiries, test rides and customers; generates invoices; "
                        + "records payments; sees financial totals.";
            case SERVICEPERSON:
                return "Manages motorcycles and inventory; sees and sets cost; can make job cards.";
            default:
                throw new IllegalArgumentException("Unknown role slug: " + slug);
        }
    }
    private static String normalizeOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
