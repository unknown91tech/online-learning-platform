package com.elearning.service;

import com.elearning.ai.GeneratedQuiz;
import com.elearning.exception.TooManyRequestsException;
import com.elearning.exception.ValidationException;
import com.elearning.web.dto.QuizDtos.QuizDto;
import com.elearning.web.dto.QuizDtos.QuizResultDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scoring, hidden answers and the per-student quiz limit. */
class QuizTest {

    private static PendingQuiz pending() {
        List<GeneratedQuiz.Question> qs = new ArrayList<>();
        for (int i = 0; i < 5; i++) {   // correct answers: 0, 1, 2, 3, 0
            qs.add(new GeneratedQuiz.Question("Q" + (i + 1), List.of("a", "b", "c", "d"), i % 4, "why " + (i + 1)));
        }
        return new PendingQuiz("quiz-1", 7L, new GeneratedQuiz("Quiz: Cells", qs));
    }

    @Test
    void theStudentNeverGetsTheAnswersBeforeSubmitting() throws Exception {
        QuizDto dto = pending().forStudent();
        assertEquals(5, dto.questions().size());
        String json = new ObjectMapper().writeValueAsString(dto);
        assertFalse(json.contains("correct"), json);
        assertFalse(json.contains("why "), "no explanations before submitting: " + json);
    }

    @Test
    void scoringCountsCorrectAnswersAndRevealsExplanations() {
        QuizResultDto result = pending().grade(List.of(0, 1, 0, 3, 2));   // right, right, wrong, right, wrong
        assertEquals(3, result.score());
        assertEquals(5, result.total());
        assertTrue(result.questions().get(0).correct());
        assertFalse(result.questions().get(2).correct());
        assertEquals(2, result.questions().get(2).correctAnswer());
        assertEquals("why 3", result.questions().get(2).explanation());
    }

    @Test
    void allAnswersAreRequired() {
        assertThrows(ValidationException.class, () -> pending().grade(List.of(0, 1, 2)));
    }

    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-12-01T10:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    @Test
    void eachStudentMayGenerateTenQuizzesPerTenMinutes() {
        TestClock clock = new TestClock();
        QuizRateLimit limit = new QuizRateLimit(clock);
        for (int i = 0; i < QuizRateLimit.MAX_QUIZZES; i++) {
            limit.acquire(1L);
        }
        assertThrows(TooManyRequestsException.class, () -> limit.acquire(1L));
        assertDoesNotThrow(() -> limit.acquire(2L), "other students are not affected");
        clock.advance(QuizRateLimit.WINDOW);
        assertDoesNotThrow(() -> limit.acquire(1L), "allowed again after 10 minutes");
    }
}
