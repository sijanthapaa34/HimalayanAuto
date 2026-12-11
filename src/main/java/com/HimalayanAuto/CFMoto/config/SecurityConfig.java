package com.HimalayanAuto.CFMoto.config;

import com.HimalayanAuto.CFMoto.security.JwtAuthenticationFilter;
import com.HimalayanAuto.CFMoto.security.JwtService;
import com.HimalayanAuto.CFMoto.serviceImpl.MyUserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Security configuration for HimalayanAuto CFMoto (dealership back office).
 *
 * REMOVED from the previous version (it belonged to a DIFFERENT application —
 * barbershop/chat project: MAIN_ADMIN, SHOP_ADMIN, BARBER, CUSTOMER roles,
 * /api/shops, /api/barbershop, /api/barber, /api/chat, /ws/chat,
 * /api/applications). None of those roles exist in this system
 * (RoleSlug: ADMIN, , SALES, SERVICE) and the
 * catch-all authenticated() made them dead rules; worse,
 * "/api/users/" + "/api/email/**" + "/api/upload/**" were permitAll —
 * open exposure of staff endpoints.
 *
 * IMPORTANT — authority contract: hasRole("ADMIN") requires
 * UserPrincipal.getAuthorities() to yield "ROLE_ADMIN" (Spring prefixes
 * ROLE_ automatically). UserPrincipal source was not provided for review —
 * verify it maps RoleSlug.name() to "ROLE_" + slug. If it returns bare
 * slugs, either fix UserPrincipal or change these rules to hasAuthority.
 *
 * Route rules below are TEMPLATES aligned with the domain model — adjust
 * the marked TODOs to your real controller paths.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtService jwtService;
    private final MyUserDetailsServiceImpl userDetailsService;

    @Value("${app.cors.allowed-origins:https://himalayanauto.com,https://staff.himalayanauto.com,http://localhost:3000}")
    private String[] allowedOrigins;

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter(jwtService, userDetailsService);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {

        http
                // JWT API — no browser session, no CSRF token usage.
                .csrf(AbstractHttpConfigurer::disable)

                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> {
                    auth
                            .requestMatchers("/error").permitAll()
                            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()

                            // ---- Auth endpoints (unauthenticated by definition) ----
                            .requestMatchers("/api/auth/login").permitAll()
                            .requestMatchers("/api/auth/refresh").permitAll()
                            .requestMatchers("/api/customers/**").permitAll()
                            .requestMatchers("/api/suppliers").permitAll()

                            // ---- Public website (read-only catalogue & CMS) ----
                            // TODO: align with your public catalogue controllers
                            .requestMatchers("/api/motorcycles/public").permitAll()
                            .requestMatchers("/api/motorcycles/public/models/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/public/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/brands/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/models/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/variants/**").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/cms/**").permitAll()

                            // ---- Public website FORMS (no auth by design) ----
                            // TODO: align with your public form controllers
                            .requestMatchers(HttpMethod.POST, "/api/public/inquiries").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/public/test-rides").permitAll()

                            // ---- Website Management (staff-curated content) ----
                            .requestMatchers("/api/website/**").hasAnyRole("ADMIN", "SALES", "SERVICE")
                            // ---- Back office: role-protected ----
                            .requestMatchers("/api/admin/**").hasAnyRole("ADMIN")
                            .requestMatchers("/api/products/**").hasAnyRole("ADMIN", "SERVICE", "SALES")
                            .requestMatchers("/api/suppliers/**").hasAnyRole("ADMIN", "SERVICE")
                            .requestMatchers("/api/motorcycles/**").hasAnyRole("ADMIN", "SERVICE", "SALES")
                            .requestMatchers("/api/sales/**").hasAnyRole("ADMIN", "SALES")
                            .requestMatchers("/api/inventory/**").hasAnyRole("ADMIN", "SERVICE")
                            .requestMatchers("/api/purchasing/**").hasAnyRole("ADMIN", "SERVICE")
                            .requestMatchers("/api/service/**").hasAnyRole("ADMIN", "SERVICE")
                            // Staff management: ADMIN only at route level; finer rules via @PreAuthorize
                            .requestMatchers("/api/users/**").hasRole("ADMIN")

                            .anyRequest().authenticated();
                })

                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

                // 401 (not 403) for missing/invalid tokens; JSON instead of the default page.
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication required\"}");
                        })
                )

                // Baseline headers (stateless JSON API behind a reverse proxy).
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                        .httpStrictTransportSecurity(hsts -> {})   // no-op when served over plain HTTP internally
                );

        return http.build();
    }

    /**
     * CORS: explicit origin allowlist from configuration.
     * The previous "*" + allowCredentials(true) combination lets ANY site
     * make credentialed calls — replaced by a strict allowlist.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of(allowedOrigins));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
