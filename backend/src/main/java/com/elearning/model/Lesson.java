package com.elearning.model;

import com.elearning.common.Validate;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

/**
 * Abstract lesson (ABSTRACTION + INHERITANCE). Every lesson has a title and a duration, but what the
 * learner actually consumes differs: a video link or a text. Subclasses decide that (POLYMORPHISM):
 * the service simply calls {@link #validateContent()} and {@link #getMainContent()} without any
 * if/else on the lesson type.
 */
@Entity
@Table(name = "lesson")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "lesson_type", discriminatorType = DiscriminatorType.STRING, length = 10)
public abstract class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "lesson_seq")
    @SequenceGenerator(name = "lesson_seq", sequenceName = "lesson_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private CourseModule module;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "duration_min", nullable = false)
    private int durationMin;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    protected Lesson() {
    }

    protected Lesson(String title, int durationMin) {
        updateBasics(title, durationMin);
    }

    public abstract LessonType getType();

    /** The video URL for a video lesson, the text for a text lesson. */
    public abstract String getMainContent();

    /** Each lesson type knows its own rules for valid content. */
    public abstract void validateContent();

    /** Replaces the type-specific content (URL or text) and validates it. */
    public abstract void changeContent(String newContent);

    public void updateBasics(String title, int durationMin) {
        this.title = Validate.text(title, "Lesson title", 200);
        this.durationMin = Validate.range(durationMin, 1, 600, "Duration (minutes)");
    }

    void attachTo(CourseModule module, int orderIndex) {
        this.module = module;
        this.orderIndex = orderIndex;
    }

    void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public Long getId() {
        return id;
    }

    public CourseModule getModule() {
        return module;
    }

    public String getTitle() {
        return title;
    }

    public int getDurationMin() {
        return durationMin;
    }

    public int getOrderIndex() {
        return orderIndex;
    }
}
