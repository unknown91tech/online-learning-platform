package com.elearning.security;

import com.elearning.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Gives services access to the logged-in user without passing it through every method. */
@Component
public class CurrentUser {

    public Optional<AppUserDetails> get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails details) {
            return Optional.of(details);
        }
        return Optional.empty();
    }

    public AppUserDetails require() {
        return get().orElseThrow(() -> new ForbiddenException("Please log in first"));
    }

    public long id() {
        return require().getId();
    }
}
