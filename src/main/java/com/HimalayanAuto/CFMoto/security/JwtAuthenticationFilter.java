package com.HimalayanAuto.CFMoto.security;

import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.serviceImpl.MyUserDetailsServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;

/**
 * Validates the Bearer token on every request and populates the
 * SecurityContext.
 *
 * Checks performed, in order:
 *  1. structural validity: signature, expiry, issuer, audience (JwtService)
 *  2. token type: only 'access' tokens authenticate requests — a stolen
 *     refresh token cannot be replayed against business endpoints
 *  3. user state: deleted / deactivated accounts are rejected (their tokens
 *     die on the next request after deactivation)
 *  4. revocation: tokens issued BEFORE User.tokensRevokedAt are rejected —
 *     this is what makes logout / password change take effect immediately
 *     (fail-closed: a token without iat is treated as revoked)
 *
 * Roles/authorities are loaded from the DATABASE on every request
 * (UserPrincipal wraps the fresh User entity) — role changes therefore take
 * effect on the next request without waiting for token expiry. The token's
 * roles claim is informational only.
 *
 * Cost: one PK lookup per authenticated request — that is the price of
 * instant revocation and instant role sync. Optional 5-second caching can
 * be added later (Caffeine) if profiling ever demands it.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final MyUserDetailsServiceImpl userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, MyUserDetailsServiceImpl userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String token = extractTokenFromRequest(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                if (jwtService.isTokenValid(token)
                        && JwtService.TYPE_ACCESS.equals(jwtService.getTokenType(token))) {

                    var userId = jwtService.getUserIdFromToken(token);
                    User user = userDetailsService.loadActiveUserById(userId);

                    if (isRevoked(token, user)) {
                        logger.debug("JWT filter: token revoked for user {} on {} {}",
                                userId, request.getMethod(), request.getRequestURI());
                    } else {
                        UserPrincipal userPrincipal = new UserPrincipal(user);
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userPrincipal,
                                        null,
                                        userPrincipal.getAuthorities()
                                );
                        authentication.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request)
                        );
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                } else {
                    logger.debug("JWT filter: missing/invalid token or wrong token type for {} {}",
                            request.getMethod(), request.getRequestURI());
                }
            } catch (Exception e) {
                logger.debug("JWT filter: authentication not established: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    /** Fail-closed: token issued before the user's revocation instant (or without iat) is rejected. */
    private boolean isRevoked(String token, User user) {
        Instant revokedAt = user.getTokensRevokedAt();
        if (revokedAt == null) {
            return false;
        }
        Instant issuedAt = jwtService.getIssuedAt(token);
        return issuedAt == null || issuedAt.isBefore(revokedAt);
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
