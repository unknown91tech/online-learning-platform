package com.elearning.security;

import com.elearning.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Brute-force protection: 5 wrong passwords block an email for 10 minutes. */
class LoginAttemptsTest {

    /** A clock the test can move forward. */
    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-11-26T10:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }

    private final TestClock clock = new TestClock();
    private final LoginAttempts attempts = new LoginAttempts(clock);

    private void fail(String email, int times) {
        for (int i = 0; i < times; i++) {
            attempts.checkAllowed(email);
            attempts.recordFailure(email);
        }
    }

    @Test
    void fourWrongPasswordsAreStillAllowed() {
        fail("mia@x.test", LoginAttempts.MAX_FAILURES - 1);
        assertDoesNotThrow(() -> attempts.checkAllowed("mia@x.test"));
    }

    @Test
    void fifthWrongPasswordBlocksThatEmailOnly() {
        fail("mia@x.test", LoginAttempts.MAX_FAILURES);
        assertThrows(TooManyRequestsException.class, () -> attempts.checkAllowed("mia@x.test"));
        assertThrows(TooManyRequestsException.class, () -> attempts.checkAllowed("  MIA@X.TEST "), "same email, other spelling");
        assertDoesNotThrow(() -> attempts.checkAllowed("arjun@x.test"), "other accounts are not affected");
    }

    @Test
    void blockEndsAfterTheWindow() {
        fail("mia@x.test", LoginAttempts.MAX_FAILURES);
        clock.advance(LoginAttempts.WINDOW.minusSeconds(1));
        assertThrows(TooManyRequestsException.class, () -> attempts.checkAllowed("mia@x.test"));
        clock.advance(Duration.ofSeconds(1));
        assertDoesNotThrow(() -> attempts.checkAllowed("mia@x.test"));
    }

    @Test
    void successfulLoginResetsTheCounter() {
        fail("mia@x.test", LoginAttempts.MAX_FAILURES - 1);
        attempts.recordSuccess("mia@x.test");
        fail("mia@x.test", LoginAttempts.MAX_FAILURES - 1);
        assertDoesNotThrow(() -> attempts.checkAllowed("mia@x.test"));
    }

    @Test
    void oldFailuresExpire() {
        fail("mia@x.test", LoginAttempts.MAX_FAILURES - 1);
        clock.advance(LoginAttempts.WINDOW);
        fail("mia@x.test", LoginAttempts.MAX_FAILURES - 1);
        assertDoesNotThrow(() -> attempts.checkAllowed("mia@x.test"), "a typo every few minutes never blocks you");
    }
}
