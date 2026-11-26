package com.elearning.security;

import com.elearning.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Security setup.
 *
 * - Passwords: BCrypt (salted, deliberately slow hash). Plain passwords are never stored.
 * - Login: POST /api/auth/login creates a server-side session; the browser gets an httpOnly,
 *   SameSite=Strict cookie (see application.properties). JavaScript cannot read it.
 * - CSRF: the cookie is SameSite=Strict and the frontend reaches the API through the same origin
 *   (Next.js proxies /api to Spring Boot), so other websites cannot send requests with the cookie.
 *   That is why Spring's CSRF token is switched off for this JSON API.
 * - Authorization: every URL prefix is tied to a role; services additionally check ownership
 *   (e.g. an instructor may only edit their own courses).
 * - Brute force: 5 wrong passwords for one email within 10 minutes block it (LoginAttempts, HTTP 429).
 * - Stale sessions: a password reset or account deletion ends existing sessions (StaleSessionFilter).
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository contextRepository,
                                                   ObjectMapper objectMapper, UserRepository users) throws Exception {
        http
                // ends sessions whose password was reset or whose account was deleted
                .addFilterBefore(new StaleSessionFilter(users), AnonymousAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .securityContext(sc -> sc.securityContextRepository(contextRepository))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health", "/api/courses", "/api/courses/**",
                                "/api/certificates/verify/**").permitAll()
                        .requestMatchers("/api/student/**").hasRole("STUDENT")
                        .requestMatchers("/api/instructor/**").hasRole("INSTRUCTOR")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) ->
                                writeError(response, objectMapper, 401, "Unauthorized", "Please log in first"))
                        .accessDeniedHandler((request, response, e) ->
                                writeError(response, objectMapper, 403, "Forbidden",
                                        "Your role is not allowed to do this")))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .deleteCookies("ELEARNING_SESSION")
                        .logoutSuccessHandler((request, response, auth) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT)));
        return http.build();
    }

    private static void writeError(HttpServletResponse response, ObjectMapper mapper, int status,
                                   String error, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("details", List.of());
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), body);
    }
}
