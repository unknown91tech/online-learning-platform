package com.elearning.model;

import com.elearning.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** A lesson the student reads. */
@Entity
@DiscriminatorValue("TEXT")
public class TextLesson extends Lesson {

    private static final int MIN_LENGTH = 20;

    @Column(columnDefinition = "TEXT")
    private String content;

    protected TextLesson() {
    }

    public TextLesson(String title, int durationMin, String content) {
        super(title, durationMin);
        this.content = content;
    }

    @Override
    public LessonType getType() {
        return LessonType.TEXT;
    }

    @Override
    public String getMainContent() {
        return content;
    }

    @Override
    public void validateContent() {
        if (content == null || content.trim().length() < MIN_LENGTH) {
            throw new ValidationException("A text lesson needs at least " + MIN_LENGTH + " characters of content");
        }
    }

    @Override
    public void changeContent(String newContent) {
        this.content = newContent;
        validateContent();
    }

    public String getContent() {
        return content;
    }
}
