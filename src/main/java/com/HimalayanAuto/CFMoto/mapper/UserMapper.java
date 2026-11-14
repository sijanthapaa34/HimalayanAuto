package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.auth.AuthDtos;
import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.identity.Permission;
import com.HimalayanAuto.CFMoto.model.identity.Role;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Maps between User entity and auth/user-management DTOs.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "roles", expression = "java(extractRoleSlugs(user.getRoles()))")
    @Mapping(target = "permissions", expression = "java(extractPermissions(user.getRoles()))")
    AuthDtos.UserResponse toAuthResponse(User user);

    @Mapping(target = "roles", expression = "java(extractRoleSlugs(user.getRoles()))")
    MiscDtos.UserManagementResponse toManagementResponse(User user);

    @Mapping(target = "roles", expression = "java(extractRoleSlugs(user.getRoles()))")
    MiscDtos.UserManagementResponseSummary toManagementResponseSummary(User user);

    @Mapping(
            target = "permissions",
            expression = "java(extractPermissionCodes(role.getPermissions()))"
    )
    MiscDtos.RoleResponse toRoleResponse(Role role);

    default List<String> extractRoleSlugs(Set<Role> roles) {
        if (roles == null) return List.of();

        return roles.stream()
                .map(role -> role.getSlug().name())
                .distinct()
                .toList();
    }

    default List<String> extractPermissions(Set<Role> roles) {
        if (roles == null) return List.of();

        return roles.stream()
                .filter(role -> role.getPermissions() != null)
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getCode)
                .distinct()
                .toList();
    }

    default List<String> extractPermissionCodes(Set<Permission> permissions) {
        if (permissions == null) return List.of();

        return permissions.stream()
                .map(Permission::getCode)
                .distinct()
                .toList();
    }
}
