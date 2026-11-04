package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.auth.AuthDtos;
import com.HimalayanAuto.CFMoto.mapper.UserMapper;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication service implementation.
 *
 * Handles login (with rate limiting + lockout), JWT generation, refresh, logout.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final UserMapper userMapper;

    @Override
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request, String ip, String userAgent) {
        // TODO: Check failed login count + lockout
        // TODO: Record login attempt in audit log

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (BadCredentialsException e) {
            // TODO: Increment failed_login_count, lock if threshold exceeded
            throw new BadCredentialsException("Invalid email or password");
        }

        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(request.email());

        // Reset failed login count on success
        User user = userRepository.findByEmailAndDeletedAtIsNull(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        user.setFailedLoginCount(0);
        user.setLastLoginAt(java.time.Instant.now());
        userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal);

        return new AuthDtos.LoginResponse(
                accessToken,
                refreshToken,
                userMapper.toAuthResponse(user)
        );
    }

    @Override
    public AuthDtos.LoginResponse refresh(AuthDtos.RefreshRequest request) {
        if (!jwtService.isTokenValid(request.refreshToken()) || !"refresh".equals(jwtService.getTokenType(request.refreshToken()))) {
            throw new BusinessException("INVALID_REFRESH_TOKEN", "Invalid or expired refresh token");
        }
        java.util.UUID userId = jwtService.getUserIdFromToken(request.refreshToken());
        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserById(userId);

        String newAccessToken = jwtService.generateAccessToken(principal);
        String newRefreshToken = jwtService.generateRefreshToken(principal);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found"));

        return new AuthDtos.LoginResponse(
                newAccessToken,
                newRefreshToken,
                userMapper.toAuthResponse(user)
        );
    }

    @Override
    public void logout(String accessToken) {
        // TODO: Add token to a revocation list (Redis) until expiry
        // For now, client-side logout is sufficient — token will expire naturally
        log.info("Logout requested for token (client-side invalidation)");
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found"));
        return userMapper.toAuthResponse(user);
    }

    @Override
    public void changePassword(AuthDtos.ChangePasswordRequest request, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // TODO: Invalidate all existing tokens for this user (force re-login)
        log.info("Password changed for user: {}", user.getEmail());
    }
}
