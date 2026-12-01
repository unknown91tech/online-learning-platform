package com.elearning.web;

import com.elearning.security.AppUserDetails;
import com.elearning.security.LoginAttempts;
import com.elearning.service.AuthService;
import com.elearning.web.dto.AuthDtos.LoginRequest;
import com.elearning.web.dto.AuthDtos.RegisterRequest;
import com.elearning.web.dto.AuthDtos.UserDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/auth/register  - sign-up as a student or an instructor
 * POST /api/auth/login     - checks email + password (BCrypt) and starts a session
 * POST /api/auth/logout    - handled by Spring Security (see SecurityConfig)
 * GET  /api/auth/me        - the logged-in user, or 401
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AuthService authService;
    private final LoginAttempts loginAttempts;

    public AuthController(AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository, AuthService authService,
                          LoginAttempts loginAttempts) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.authService = authService;
        this.loginAttempts = loginAttempts;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public UserDto login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest,
                         HttpServletResponse httpResponse) {
        String email = request.email().trim();
        loginAttempts.checkAllowed(email);   // 429 after too many wrong passwords (brute-force protection)
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (AuthenticationException e) {
            loginAttempts.recordFailure(email);
            throw e;
        }
        loginAttempts.recordSuccess(email);

        // new session id after login (protects against session fixation)
        HttpSession old = httpRequest.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
        return authService.me();
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUserDetails)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(authService.me());
    }
}
