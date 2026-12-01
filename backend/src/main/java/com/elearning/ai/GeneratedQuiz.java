package com.elearning.ai;

import java.io.Serializable;
import java.util.List;

/**
 * A quiz as the AI returns it (JSON -> record). Contains the correct answers, so it never goes to the
 * browser as it is: the service only sends the questions and keeps this object in the user's session.
 */
public record GeneratedQuiz(String title, List<Question> questions) implements Serializable {

    public record Question(String question, List<String> options, Integer correctAnswer, String explanation)
            implements Serializable {
    }
}
