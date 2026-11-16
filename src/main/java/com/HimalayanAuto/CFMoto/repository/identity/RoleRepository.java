package com.HimalayanAuto.CFMoto.repository.identity;

import com.HimalayanAuto.CFMoto.model.common.enums.RoleSlug;
import com.HimalayanAuto.CFMoto.model.identity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findBySlug(RoleSlug slug);
}
