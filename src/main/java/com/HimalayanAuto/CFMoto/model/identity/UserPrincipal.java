package com.HimalayanAuto.CFMoto.model.identity;

import com.HimalayanAuto.CFMoto.model.common.enums.RoleSlug;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class UserPrincipal implements UserDetails {

    private final User user;

    public UserPrincipal(User user) {
        this.user = user;
    }

    // Convert all assigned roles into Spring Security authorities.
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        return user.getRoles()
                .stream()
                .map(Role::getSlug)
                .map(RoleSlug::name)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toSet());
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    // UUID because your BaseEntity uses UUID.
    public UUID getId() {
        return user.getId();
    }

    public String getFullName() {
        return user.getFullName();
    }

    public String getPhone() {
        return user.getPhone();
    }

    public Set<Role> getRoles() {
        return user.getRoles();
    }

    public boolean hasRole(RoleSlug slug) {
        return user.hasRole(slug);
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        Instant lockedUntil = user.getLockedUntil();

        return lockedUntil == null ||
                !lockedUntil.isAfter(Instant.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(user.getIsActive())
                && user.getDeletedAt() == null;
    }
}