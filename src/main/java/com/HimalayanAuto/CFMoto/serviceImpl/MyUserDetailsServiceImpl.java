package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class MyUserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepo;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepo.findByEmailAndDeletedAtIsNull(email)
                .orElseThrow(() -> {
                    log.warn("Authentication failed: user not found");
                    return new UsernameNotFoundException(
                            "User not found with email: " + email
                    );
                });

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            log.warn("Authentication failed: account disabled: {}", email);
            throw new UsernameNotFoundException("Account is disabled: " + email);
        }

        log.debug("User loaded for authentication: {}", user.getId());

        return new UserPrincipal(user);
    }

    /**
     * PK-based lookup used by the JWT filter and token refresh.
     * Rejects soft-deleted and deactivated users, so their tokens die on
     * first use after deactivation.
     */
    @Transactional(readOnly = true)
    public UserDetails loadUserById(UUID id)
            throws UsernameNotFoundException {
        return new UserPrincipal(loadActiveUserById(id));
    }

    /**
     * Entity-level loader for the JWT filter: the filter additionally needs
     * User.tokensRevokedAt, which UserDetails does not expose. One query
     * serves both the revocation check and the principal construction.
     */
    @Transactional(readOnly = true)
    public User loadActiveUserById(UUID id)
            throws UsernameNotFoundException {

        return userRepo.findById(id)
                .filter(u -> u.getDeletedAt() == null && Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> {
                    log.warn("Authentication failed: user not found or inactive: {}", id);
                    return new UsernameNotFoundException(
                            "User not found or inactive with id: " + id
                    );
                });
    }
}
