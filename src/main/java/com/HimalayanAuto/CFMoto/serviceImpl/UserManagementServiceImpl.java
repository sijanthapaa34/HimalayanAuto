package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.exception.UserNotActiveException;
import com.HimalayanAuto.CFMoto.mapper.UserMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.RoleSlug;
import com.HimalayanAuto.CFMoto.model.identity.Role;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.repository.identity.RefreshTokenRepository;
import com.HimalayanAuto.CFMoto.repository.identity.RoleRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.security.PasswordPolicy;
import com.HimalayanAuto.CFMoto.service.UserManagementService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Staff user administration with privilege-escalation guards.
 *
 * Authorization model (roles = RoleSlug: OWNER, MANAGER, SALESPERSON,
 * SERVICEPERSON; fine-grained checks stay in method security):
 *  - an actor holding OWNER may grant ANY role; any other actor may only
 *    GRANT roles the actor holds themselves (you cannot create an OWNER
 *    unless you are an OWNER). CHANGED (bootstrap round): previously even
 *    an OWNER could only grant roles they held, which made an OWNER who
 *    holds only the OWNER role — e.g. the bootstrap admin — unable to
 *    create any other staff, although /api/users/** is OWNER-only anyway.
 *  - modifying or deactivating a user who holds OWNER requires the actor
 *    to be an OWNER
 *  - the dealership must always keep at least one ACTIVE owner — the last
 *    active OWNER cannot be demoted, deactivated or stripped of the role
 *  - you cannot deactivate yourself and you cannot change your own roles
 *    (self-serve escalation/deactivation bypass, incl. via update())
 *
 * Role changes and deactivation revoke the target's live sessions
 * (tokensRevokedAt + refresh tokens), so demotion takes effect on the
 * target's very next request.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserManagementServiceImpl implements UserManagementService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final RefreshTokenRepository refreshTokenRepo;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final AuthAuditLogger audit;

    private final EntityManager em;

    // ---------------------------------------------------------------- create

    @Override
    public MiscDtos.UserManagementResponse create(MiscDtos.CreateUserRequest req, UserPrincipal actor) {
        String email = normalizeEmail(req.email());

        if (userRepo.existsByEmailAndDeletedAtIsNull(email)) {
            throw new BusinessException("DUPLICATE_EMAIL", "Email already in use: " + email);
        }
        passwordPolicy.validate(req.password(), email);

        User actorEntity = requireActor(actor);
        Set<Role> roles = resolveRoles(req.roleIds() == null
                ? Set.of()
                : new HashSet<>(req.roleIds())
        );
        assertActorMayGrant(actorEntity, roles);

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName());
        user.setPhone(req.phone());
        user.setIsActive(true);
        user.setFailedLoginCount(0);
        user.setRoles(roles);
        try {
            user = userRepo.save(user);
        } catch (DataIntegrityViolationException e) {
            // uk_users_email — the pre-check above can race with a parallel create.
            throw new BusinessException("DUPLICATE_EMAIL", "Email already in use: " + email);
        }
        log.info("User created: {} by {}", user.getEmail(), actor.getUsername());
        audit.userEvent(actor.getId(), "user.create", user.getId(), "Created user " + user.getEmail(), null, null);
        return mapper.toManagementResponse(user);
    }

    // ----------------------------------------------------------------- read

    @Override
    @Transactional(readOnly = true)
    public MiscDtos.UserManagementResponse getById(UUID id) {
        return mapper.toManagementResponse(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiscDtos.UserManagementResponseSummary> list() {
        return userRepo.findAll().stream()
                .filter(u -> u.getDeletedAt() == null)
                .map(mapper::toManagementResponseSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiscDtos.RoleResponse> listRoles() {
        return roleRepo.findAll().stream()
                .map(mapper::toRoleResponse).toList();
    }

    // ---------------------------------------------------------------- update

    @Override
    public MiscDtos.UserManagementResponse update(UUID id, MiscDtos.UpdateUserRequest req, UserPrincipal actor) {
        User actorEntity = requireActor(actor);
        User user = findActive(id);

        boolean isSelf = user.getId().equals(actor.getId());
        boolean wasActive = Boolean.TRUE.equals(user.getIsActive()); // ADDED (bootstrap round)

        // Only an OWNER may modify a user who holds OWNER (escalation guard).
        if (!isSelf && user.hasRole(RoleSlug.OWNER) && !actorEntity.hasRole(RoleSlug.OWNER)) {
            throw new BusinessException("OWNER_TARGET_REQUIRES_OWNER",
                    "Only an OWNER can modify a user holding the OWNER role");
        }

        if (req.fullName() != null) user.setFullName(req.fullName());
        if (req.phone() != null) user.setPhone(req.phone());

        // Self-deactivation bypass via update() — blocked.
        if (isSelf && Boolean.FALSE.equals(req.isActive())) {
            throw new BusinessException("CANNOT_DEACTIVATE_SELF",
                    "You cannot deactivate your own account. Ask another OWNER/MANAGER.");
        }
        if (req.isActive() != null) {
            user.setIsActive(req.isActive());
        }
        // ADDED (bootstrap round): deactivating through update() must behave
        // like deactivate() — the target loses live sessions.
        boolean deactivating = wasActive && Boolean.FALSE.equals(req.isActive());

        // Self role change — blocked (cannot grant yourself OWNER, cannot
        // lock yourself out of admin capabilities by accident or malice).
        if (req.roleIds() != null && isSelf) {
            throw new BusinessException("CANNOT_CHANGE_OWN_ROLES",
                    "Roles cannot be changed on your own account. Ask another admin.");
        }

        if (req.roleIds() != null) {
            Set<Role> requested = resolveRoles(req.roleIds() == null
                    ? Set.of()
                    : new HashSet<>(req.roleIds())
            );
            assertActorMayGrant(actorEntity, requested);

            // Last-active-OWNER protection: demoting the final owner is denied.
            if (user.hasRole(RoleSlug.OWNER)
                    && requested.stream().noneMatch(r -> r.getSlug() == RoleSlug.OWNER)
                    && countActiveOwners() <= 1) {
                throw new BusinessException("LAST_OWNER",
                        "Cannot remove the OWNER role from the last active owner");
            }

            boolean roleChangeMakesOwner = requested.stream().anyMatch(r -> r.getSlug() == RoleSlug.OWNER);
            user.setRoles(requested);

            // Role changes revoke live sessions so new roles apply on the
            // target's next request (and demotions bite immediately).
            revokeTargetSessions(user); // CHANGED (bootstrap round): pass the entity

            audit.userEvent(actor.getId(), "user.update", user.getId(),
                    (roleChangeMakesOwner ? "Granted OWNER; " : "") + "roles changed", null, null);
        } else {
            if (deactivating) {
                revokeTargetSessions(user);
            }
            audit.userEvent(actor.getId(), "user.update", user.getId(),
                    (deactivating ? "Deactivated via update; " : "") + "Profile updated", null, null);
        }

        user = userRepo.save(user);
        return mapper.toManagementResponse(user);
    }

    // ------------------------------------------------------------ deactivate

    @Override
    public void deactivate(UUID id, UserPrincipal actor) {
        User actorEntity = requireActor(actor);
        User user = userRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));

        if (user.getId().equals(actor.getId())) {
            throw new BusinessException("CANNOT_DEACTIVATE_SELF", "You cannot deactivate your own account");
        }
        if (user.getDeletedAt() != null) {
            throw new ResourceNotFoundException("User", id);
        }
        if (user.hasRole(RoleSlug.OWNER) && !actorEntity.hasRole(RoleSlug.OWNER)) {
            throw new BusinessException("OWNER_TARGET_REQUIRES_OWNER",
                    "Only an OWNER can deactivate a user holding the OWNER role");
        }
        if (user.hasRole(RoleSlug.OWNER) && countActiveOwners() <= 1) {
            throw new BusinessException("LAST_OWNER",
                    "Cannot deactivate the last active owner");
        }

        user.setIsActive(false);
        user.setDeletedAt(Instant.now());
        userRepo.save(user);

        // Kill live sessions of the deactivated account immediately.
        revokeTargetSessions(user); // CHANGED (bootstrap round): pass the entity

        log.info("User deactivated: {} by {}", user.getEmail(), actor.getUsername());
        audit.userEvent(actor.getId(), "user.deactivate", user.getId(),
                "Deactivated user " + user.getEmail(), null, null);
    }

    // ---------------------------------------------------------------- helpers

    private User findActive(UUID id) {
        return userRepo.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new UserNotActiveException("User not active with id "+ id));
    }

    private User requireActor(UserPrincipal actor) {
        return userRepo.findById(actor.getId())
                .filter(u -> u.getDeletedAt() == null && Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> new BusinessException("ACTOR_NOT_FOUND",
                        "Acting user not found or inactive"));
    }

    /** Resolve role ids → Role rows; unknown/empty sets are rejected (never silently dropped). */
    private Set<Role> resolveRoles(Set<UUID> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new BusinessException("ROLES_REQUIRED", "At least one role must be assigned");
        }
        Set<Role> roles = new HashSet<>(roleRepo.findAllById(roleIds));
        if (roles.size() != roleIds.size()) {
            throw new BusinessException("ROLE_NOT_FOUND",
                    "One or more roleIds do not exist. Requested: " + roleIds);
        }
        return roles;
    }

    /**
     * Privilege-escalation guard.
     *
     * CHANGED (bootstrap round): an actor holding OWNER may grant ANY role.
     * /api/users/** is OWNER-only at the route level (SecurityConfig), so
     * without this bypass an OWNER who holds only the OWNER role — e.g. the
     * freshly bootstrapped admin — could not create any MANAGER /
     * SALESPERSON / SERVICEPERSON staff at all. Non-OWNER actors (possible
     * only if method security later opens these endpoints to them) still may
     * only grant roles they hold themselves, and the OWNER-target guards in
     * update()/deactivate() remain in force.
     */
    private void assertActorMayGrant(User actorEntity, Set<Role> requested) {
        if (actorEntity.hasRole(RoleSlug.OWNER)) {
            return;
        }
        Set<RoleSlug> actorSlugs = actorEntity.getRoles().stream()
                .map(Role::getSlug).collect(Collectors.toSet());
        for (Role r : requested) {
            if (!actorSlugs.contains(r.getSlug())) {
                throw new BusinessException("PRIVILEGE_ESCALATION",
                        "You cannot assign the role " + r.getSlug()
                                + " because you do not hold it yourself");
            }
        }
    }

    /** Number of active, non-deleted users holding the OWNER role. */
    private long countActiveOwners() {
        return em.createQuery(
                        "SELECT COUNT(u) FROM User u JOIN u.roles r " +
                                "WHERE r.slug = :slug AND u.deletedAt IS NULL AND u.isActive = true",
                        Long.class)
                .setParameter("slug", RoleSlug.OWNER)
                .getSingleResult();
    }

    /**
     * Kills every live session of the target: refresh tokens are revoked in
     * the repository and the user's tokensRevokedAt stamp is set so the JWT
     * filter rejects access tokens issued before it.
     *
     * CHANGED (bootstrap round): tokensRevokedAt is now set on the managed
     * entity instead of a bulk JPQL UPDATE. A bulk update bypasses the
     * persistence context, and the flush of the managed User later in the
     * same transaction (userRepo.save + commit-time dirty check) rewrote the
     * row from the stale in-memory snapshot — silently UNDOING the
     * revocation (tokens_revoked_at back to NULL). Writing the field through
     * the entity is flush-safe with or without @DynamicUpdate.
     */
    private void revokeTargetSessions(User user) {
        Instant now = Instant.now();
        user.setTokensRevokedAt(now);
        refreshTokenRepo.revokeAllByUserId(user.getId(), now);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
