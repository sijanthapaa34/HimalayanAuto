package com.HimalayanAuto.CFMoto.repository.identity;

import com.HimalayanAuto.CFMoto.model.identity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
}
