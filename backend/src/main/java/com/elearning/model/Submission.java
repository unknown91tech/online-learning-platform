package com.elearning.model;

import com.elearning.common.Validate;
import com.elearning.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A student's answer to an assignment.
 *
 * ENCAPSULATION: there is no setGrade(). The only way to grade is {@link #grade(int, String)},
 * which enforces 0 <= points <= maxPoints. No screen, importer or bug can store an invalid grade.
 */
@Entity
@Table(name = "submission")
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "submission_seq")
    @SequenceGenerator(name = "submission_seq", sequenceName = "submission_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Column(nullable = false)
    private boolean late;

    private Integer grade;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    protected Submission() {
    }

    public Submission(Assignment assignment, Student student, String content, Instant submittedAt) {
        this.assignment = assignment;
        this.student = student;
        setContent(content, submittedAt);
    }

    /** Students may update their answer until it has been graded. Late flag is recalculated. */
    public void resubmit(String content, Instant submittedAt) {
        if (isGraded()) {
            throw new ValidationException("This submission was already graded and cannot be changed");
        }
        setContent(content, submittedAt);
    }

    private void setContent(String content, Instant submittedAt) {
        this.content = Validate.text(content, "Submission", 20_000);
        this.submittedAt = submittedAt;
        this.late = assignment.isPastDeadline(submittedAt);
    }

    public void grade(int points, String feedback) {
        if (points < 0 || points > assignment.getMaxPoints()) {
            throw new ValidationException("Grade must be between 0 and " + assignment.getMaxPoints());
        }
        this.grade = points;
        this.feedback = Validate.optionalText(feedback, "Feedback", 5000);
    }

    public boolean isGraded() {
        return grade != null;
    }

    public boolean isPassed() {
        return grade != null && grade >= assignment.getPassPoints();
    }

    public Long getId() {
        return id;
    }

    public Assignment getAssignment() {
        return assignment;
    }

    public Student getStudent() {
        return student;
    }

    public String getContent() {
        return content;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public boolean isLate() {
        return late;
    }

    public Integer getGrade() {
        return grade;
    }

    public String getFeedback() {
        return feedback;
    }

}
