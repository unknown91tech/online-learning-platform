package com.elearning.ai;

/**
 * INTERFACE: "turn lesson text into a quiz". The service only knows this contract, not which AI is behind
 * it (POLYMORPHISM): the real implementation calls an AI provider, the unit tests use a fake one.
 */
public interface QuizGenerator {

    int QUESTIONS = 5;
    int OPTIONS = 4;

    /**
     * Asks the AI for a quiz about the given text. The result is NOT validated yet (see QuizValidator).
     *
     * @throws AiResponseException if the AI answered with something that isn't the expected JSON
     */
    GeneratedQuiz generate(String lessonTitle, String lessonText);
}
