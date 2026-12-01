package com.elearning.service;

import com.elearning.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protects the AI quota (and any bill): each student may generate at most {@value #MAX_QUIZZES} quizzes
 * within {@link #WINDOW}. Kept in memory, like the login limit.
 */
@Component
public class QuizRateLimit {

    static final int MAX_QUIZZES = 10;
    static final Duration WINDOW = Duration.ofMinutes(10);

    private final Map<Long, Deque<Instant>> recent = new ConcurrentHashMap<>();
    private final Clock clock;

    public QuizRateLimit() {
        this(Clock.systemUTC());
    }

    QuizRateLimit(Clock clock) {
        this.clock = clock;
    }

    /** Counts one quiz for this student, or throws 429 if the limit is reached. */
    public void acquire(long studentId) {
        Instant now = clock.instant();
        Deque<Instant> times = recent.computeIfAbsent(studentId, id -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && !now.isBefore(times.peekFirst().plus(WINDOW))) {
                times.pollFirst();
            }
            if (times.size() >= MAX_QUIZZES) {
                long minutes = Math.max(1, Duration.between(now, times.peekFirst().plus(WINDOW)).toMinutes() + 1);
                throw new TooManyRequestsException("You have generated " + MAX_QUIZZES
                        + " quizzes in the last 10 minutes. Try again in " + minutes
                        + (minutes == 1 ? " minute." : " minutes."));
            }
            times.addLast(now);
        }
    }
}
