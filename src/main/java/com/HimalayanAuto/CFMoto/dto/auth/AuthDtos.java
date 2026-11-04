package com.HimalayanAuto.CFMoto.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthDtos() {

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password
    ) {}

    public record LoginResponse(
            String accessToken,
            String refreshToken,
            UserResponse user
    ) {}

    public record RefreshRequest(
            @NotBlank String refreshToken
    ) {}

    public record UserResponse(
            java.util.UUID id,
            String email,
            String fullName,
            String phone,
            java.util.List<String> roles,
            java.util.List<String> permissions,
            java.time.Instant lastLoginAt
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8) String newPassword
    ) {}
}
