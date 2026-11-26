package com.elearning.security;

import com.elearning.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Ends sessions that are no longer valid. The session remembers the password hash from the moment of
 * login (see {@link AppUserDetails}). On every logged-in request it is compared with the database:
 * if an admin has reset the password, or deleted the account, the old session is thrown away and the
 * request continues as "not logged in" (protected pages then answer 401).
 *
 * Without this, a stolen session would keep working after a password reset until it timed out.
 */
public class StaleSessionFilter extends OncePerRequestFilter {

    private final UserRepository users;

    public StaleSessionFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
            String currentHash = users.findPasswordHashById(user.getId()).orElse(null);
            if (currentHash == null || !currentHash.equals(user.getPassword())) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            }
        }
        chain.doFilter(request, response);
    }
}
