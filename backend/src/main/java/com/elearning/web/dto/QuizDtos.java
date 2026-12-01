package com.elearning.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request/response objects for the AI quiz. The quiz sent to the browser never contains the answers. */
public final class QuizDtos {

    private QuizDtos() {
    }

    /** What the student sees before submitting: questions and options only. */
    public record QuizDto(String quizId, long lessonId, String title, List<QuestionDto> questions) {
    }

    public record QuestionDto(int number, String question, List<String> options) {
    }

    /** The student's choice for each question, in order (index 0-3 of the option). */
    public record QuizSubmission(
            @NotNull @Size(min = 5, max = 5, message = "answer all 5 questions")
            List<@NotNull @Min(0) @Max(3) Integer> answers) {
    }

    /** After submitting: score plus, per question, the right answer and the explanation. */
    public record QuizResultDto(int score, int total, List<AnswerDto> questions) {
    }

    public record AnswerDto(int number, String question, List<String> options, int chosenAnswer,
                            int correctAnswer, boolean correct, String explanation) {
    }
}
