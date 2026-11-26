package com.elearning.security;

import com.elearning.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brute-force protection for the login: after {@value #MAX_FAILURES} wrong passwords for the same email
 * within {@link #WINDOW}, that email is blocked until the window has passed. A successful login resets
 * the counter.
 *
 * Counted per email, not per IP address: in production every request reaches the backend through the
 * Vercel proxy, so many users can share one IP and blocking it would lock everyone out.
 * The counters live in memory, so a restart clears them (fine for a single server).
 */
@Component
public class LoginAttempts {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(10);

    private record Failures(int count, Instant firstAt) {
    }

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttempts() {
        this(Clock.systemUTC());
    }

    LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    /** Throws 429 while the email is blocked. Called before the password is checked. */
    public void checkAllowed(String email) {
        Failures f = current(key(email));
        if (f != null && f.count() >= MAX_FAILURES) {
            long minutes = Math.max(1, Duration.between(clock.instant(), f.firstAt().plus(WINDOW)).toMinutes() + 1);
            throw new TooManyRequestsException("Too many failed login attempts. Try again in " + minutes
                    + (minutes == 1 ? " minute." : " minutes."));
        }
    }

    public void recordFailure(String email) {
        Instant now = clock.instant();
        failures.compute(key(email), (k, f) -> {
            if (f == null || expired(f, now)) {
                return new Failures(1, now);
            }
            return new Failures(f.count() + 1, f.firstAt());
        });
    }

    public void recordSuccess(String email) {
        failures.remove(key(email));
    }

    private Failures current(String key) {
        Failures f = failures.get(key);
        if (f != null && expired(f, clock.instant())) {
            failures.remove(key, f);
            return null;
        }
        return f;
    }

    private static boolean expired(Failures f, Instant now) {
        return !now.isBefore(f.firstAt().plus(WINDOW));
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
