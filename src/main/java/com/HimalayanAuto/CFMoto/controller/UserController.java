package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.UserManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * User controller — staff account CRUD (credentials, roles, permissions).
 *
 * Different from StaffController (which handles operational concerns like
 * shifts and workload). This controller handles: create account, assign
 * roles, deactivate, list roles + permissions.
 *
 * OWNER only.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserManagementService userManagementService;

    //updated check needed.
    @GetMapping
    public ResponseEntity<ApiResponse<List<MiscDtos.UserManagementResponseSummary>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(userManagementService.list()));
    }

    //no update done.
    @GetMapping("/roles")
    public ResponseEntity<ApiResponse<List<MiscDtos.RoleResponse>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.ok(userManagementService.listRoles()));
    }

    //fixed error thrown from resource not found to user not active
    @GetMapping("/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    public ResponseEntity<ApiResponse<MiscDtos.UserManagementResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(userManagementService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MiscDtos.UserManagementResponse>> create(
            @Valid @RequestBody MiscDtos.CreateUserRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(userManagementService.create(request, actor)));
    }

    //changed the service implementation needs check. remove the deactivate and activate freature from update
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MiscDtos.UserManagementResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody MiscDtos.UpdateUserRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(userManagementService.update(id, request, actor)));
    }

    //this can only deactivate
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivate(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        userManagementService.deactivate(id, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    //this endpoint can only activate
    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<Void>> activate(@PathVariable UUID id,
                                                      @AuthenticationPrincipal UserPrincipal actor) {
        userManagementService.activate(id, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
