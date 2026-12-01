package com.elearning.ai;

import com.elearning.exception.ServiceUnavailableException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The AI's answer is checked in Java before any student sees it. */
class QuizValidatorTest {

    static GeneratedQuiz.Question question(int n) {
        return new GeneratedQuiz.Question("  Question " + n + "?  ", List.of("A", "B", "C", "D"), n % 4, "Because.");
    }

    static GeneratedQuiz validQuiz() {
        List<GeneratedQuiz.Question> qs = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            qs.add(question(i));
        }
        return new GeneratedQuiz("Quiz: Java", qs);
    }

    private static GeneratedQuiz with(int index, GeneratedQuiz.Question replacement) {
        List<GeneratedQuiz.Question> qs = new ArrayList<>(validQuiz().questions());
        qs.set(index, replacement);
        return new GeneratedQuiz("Quiz", qs);
    }

    @Test
    void validQuizPassesAndIsTrimmed() {
        GeneratedQuiz clean = QuizValidator.validate(validQuiz(), "fallback");
        assertEquals(5, clean.questions().size());
        assertEquals("Question 1?", clean.questions().get(0).question());
        assertEquals("Quiz: Java", clean.title());
    }

    @Test
    void missingTitleGetsTheFallback() {
        GeneratedQuiz noTitle = new GeneratedQuiz(" ", validQuiz().questions());
        assertEquals("Quiz: Lists", QuizValidator.validate(noTitle, "Quiz: Lists").title());
    }

    @Test
    void wrongNumberOfQuestionsIsRejected() {
        GeneratedQuiz four = new GeneratedQuiz("Q", validQuiz().questions().subList(0, 4));
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(four, "f"));
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(new GeneratedQuiz("Q", null), "f"));
    }

    @Test
    void badQuestionsAreRejected() {
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(
                with(0, new GeneratedQuiz.Question("Q?", List.of("A", "B", "C"), 0, "x")), "f"), "3 options");
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(
                with(1, new GeneratedQuiz.Question("Q?", List.of("A", "B", "a", "D"), 0, "x")), "f"), "duplicate option");
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(
                with(2, new GeneratedQuiz.Question("Q?", List.of("A", "B", "C", "D"), 4, "x")), "f"), "answer index 4");
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(
                with(3, new GeneratedQuiz.Question("Q?", List.of("A", "B", "C", "D"), null, "x")), "f"), "no answer");
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(
                with(4, new GeneratedQuiz.Question("Q?", List.of("A", "B", "C", "D"), 1, " ")), "f"), "no explanation");
        assertThrows(AiResponseException.class, () -> QuizValidator.validate(
                with(0, new GeneratedQuiz.Question("", List.of("A", "B", "C", "D"), 1, "x")), "f"), "empty question");
    }

    @Test
    void responseParsingHandlesPlainJsonAndCodeFences() {
        OpenAiCompatibleQuizGenerator gen = new OpenAiCompatibleQuizGenerator(new ObjectMapper(),
                "http://localhost:1/v1", "", "", 5);
        String quizJson = "{\\\"title\\\":\\\"T\\\",\\\"questions\\\":[{\\\"question\\\":\\\"Q?\\\",\\\"options\\\":[\\\"a\\\",\\\"b\\\",\\\"c\\\",\\\"d\\\"],\\\"correctAnswer\\\":2,\\\"explanation\\\":\\\"e\\\"}]}";
        String plain = "{\"choices\":[{\"message\":{\"content\":\"" + quizJson + "\"}}]}";
        assertEquals(2, gen.parseResponse(plain).questions().get(0).correctAnswer());

        String fenced = "{\"choices\":[{\"message\":{\"content\":\"```json\\n" + quizJson + "\\n```\"}}]}";
        assertEquals("T", gen.parseResponse(fenced).title());

        assertThrows(AiResponseException.class, () -> gen.parseResponse("{\"choices\":[{\"message\":{\"content\":\"Sorry!\"}}]}"));
        assertThrows(AiResponseException.class, () -> gen.parseResponse("{\"choices\":[]}"));
    }

    @Test
    void withoutKeyTheServerExplainsThatAiIsNotSetUp() {
        OpenAiCompatibleQuizGenerator gen = new OpenAiCompatibleQuizGenerator(new ObjectMapper(),
                "http://localhost:1/v1", "", "", 5);
        assertThrows(ServiceUnavailableException.class, () -> gen.generate("Title", "text"));
    }
}
