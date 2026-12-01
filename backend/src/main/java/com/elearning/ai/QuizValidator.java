package com.elearning.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Checks what the AI returned before any student sees it. AI output can be wrong, so every rule is
 * checked in Java: exactly 5 questions, each with 4 different non-empty options, exactly one correct answer
 * (index 0-3) and an explanation. Returns a cleaned copy (trimmed text, default title).
 */
public final class QuizValidator {

    private static final int MAX_TEXT = 500;

    private QuizValidator() {
    }

    public static GeneratedQuiz validate(GeneratedQuiz quiz, String fallbackTitle) {
        if (quiz == null || quiz.questions() == null) {
            throw new AiResponseException("no questions");
        }
        if (quiz.questions().size() != QuizGenerator.QUESTIONS) {
            throw new AiResponseException("expected " + QuizGenerator.QUESTIONS + " questions, got "
                    + quiz.questions().size());
        }
        List<GeneratedQuiz.Question> clean = new ArrayList<>();
        for (int i = 0; i < quiz.questions().size(); i++) {
            GeneratedQuiz.Question q = quiz.questions().get(i);
            String where = "question " + (i + 1) + ": ";
            if (q == null) {
                throw new AiResponseException(where + "missing");
            }
            String text = text(q.question(), where + "text");
            if (q.options() == null || q.options().size() != QuizGenerator.OPTIONS) {
                throw new AiResponseException(where + "needs exactly " + QuizGenerator.OPTIONS + " options");
            }
            List<String> options = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (String option : q.options()) {
                String o = text(option, where + "option");
                if (!seen.add(o.toLowerCase(Locale.ROOT))) {
                    throw new AiResponseException(where + "options are not all different");
                }
                options.add(o);
            }
            Integer correct = q.correctAnswer();
            if (correct == null || correct < 0 || correct >= QuizGenerator.OPTIONS) {
                throw new AiResponseException(where + "correctAnswer must be 0 to " + (QuizGenerator.OPTIONS - 1));
            }
            clean.add(new GeneratedQuiz.Question(text, List.copyOf(options), correct,
                    text(q.explanation(), where + "explanation")));
        }
        String title = quiz.title() == null || quiz.title().isBlank()
                ? fallbackTitle
                : quiz.title().trim();
        return new GeneratedQuiz(title.length() > 200 ? title.substring(0, 200) : title, List.copyOf(clean));
    }

    private static String text(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new AiResponseException(what + " is empty");
        }
        String t = value.trim();
        if (t.length() > MAX_TEXT) {
            throw new AiResponseException(what + " is too long");
        }
        return t;
    }
}
