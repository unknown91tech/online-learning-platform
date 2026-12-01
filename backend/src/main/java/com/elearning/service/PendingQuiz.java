package com.elearning.service;

import com.elearning.ai.GeneratedQuiz;
import com.elearning.exception.ValidationException;
import com.elearning.web.dto.QuizDtos.AnswerDto;
import com.elearning.web.dto.QuizDtos.QuestionDto;
import com.elearning.web.dto.QuizDtos.QuizDto;
import com.elearning.web.dto.QuizDtos.QuizResultDto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A generated quiz waiting to be answered. It lives in the student's server-side session, so the correct
 * answers never leave the server before the student submits (ENCAPSULATION: the browser only ever gets
 * {@link #forStudent()} without answers, and {@link #grade(List)} once the answers are in).
 */
public record PendingQuiz(String id, long lessonId, GeneratedQuiz quiz) implements Serializable {

    /** The quiz without the correct answers and explanations. */
    public QuizDto forStudent() {
        List<QuestionDto> questions = new ArrayList<>();
        for (int i = 0; i < quiz.questions().size(); i++) {
            GeneratedQuiz.Question q = quiz.questions().get(i);
            questions.add(new QuestionDto(i + 1, q.question(), q.options()));
        }
        return new QuizDto(id, lessonId, quiz.title(), questions);
    }

    /** Scores the student's answers and reveals the correct answers with explanations. */
    public QuizResultDto grade(List<Integer> answers) {
        if (answers == null || answers.size() != quiz.questions().size()) {
            throw new ValidationException("Answer all " + quiz.questions().size() + " questions");
        }
        List<AnswerDto> results = new ArrayList<>();
        int score = 0;
        for (int i = 0; i < quiz.questions().size(); i++) {
            GeneratedQuiz.Question q = quiz.questions().get(i);
            int chosen = answers.get(i);
            boolean correct = chosen == q.correctAnswer();
            if (correct) {
                score++;
            }
            results.add(new AnswerDto(i + 1, q.question(), q.options(), chosen, q.correctAnswer(), correct,
                    q.explanation()));
        }
        return new QuizResultDto(score, quiz.questions().size(), results);
    }
}
