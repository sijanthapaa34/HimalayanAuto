package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.List;
import java.util.UUID;

public interface UserManagementService {
    MiscDtos.UserManagementResponse create(MiscDtos.CreateUserRequest req, UserPrincipal actor);
    MiscDtos.UserManagementResponse getById(UUID id);
    User findById(UUID id);
    MiscDtos.UserManagementResponse update(UUID id, MiscDtos.UpdateUserRequest req, UserPrincipal actor);
    void deactivate(UUID id, UserPrincipal actor);
    void activate(UUID id, UserPrincipal actor);
    List<MiscDtos.UserManagementResponseSummary> list();
    List<MiscDtos.RoleResponse> listRoles();
}
