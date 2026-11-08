package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.auth.AuthDtos;
import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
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

    UserMapper INSTANCE = Mappers.getMapper(UserMapper.class);

    @Mapping(target = "roles", expression = "java(extractRoleSlugs(user.getRoles()))")
    @Mapping(target = "permissions", expression = "java(extractPermissions(user.getRoles()))")
    AuthDtos.UserResponse toAuthResponse(User user);

    @Mapping(target = "roles", expression = "java(extractRoleSlugs(user.getRoles()))")
    @Mapping(target = "permissions", ignore = true)
    MiscDtos.UserManagementResponse toManagementResponse(User user);

    MiscDtos.RoleResponse toRoleResponse(Role role);

    @Named("extractRoleSlugs")
    default List<String> extractRoleSlugs(Set<Role> roles) {
        if (roles == null) return List.of();
        return roles.stream()
                .map(r -> r.getSlug().name())
                .collect(Collectors.toList());
    }

    @Named("extractPermissions")
    default List<String> extractPermissions(Set<Role> roles) {
        if (roles == null) return List.of();
        return roles.stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getCode())
                .distinct()
                .collect(Collectors.toList());
    }
}
