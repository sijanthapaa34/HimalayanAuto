package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.auth.AuthDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

public interface AuthService {
    AuthDtos.LoginResponse login(AuthDtos.LoginRequest request, String ip, String userAgent);
    AuthDtos.LoginResponse refresh(AuthDtos.RefreshRequest request);
    void logout(String accessToken);
    AuthDtos.UserResponse getCurrentUser(UserPrincipal principal);
    void changePassword(AuthDtos.ChangePasswordRequest request, UserPrincipal principal);
}
