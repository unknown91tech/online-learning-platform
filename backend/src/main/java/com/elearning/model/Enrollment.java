package com.elearning.model;

import com.elearning.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Links a student to a course. The status can only change through methods
 * (complete, drop, reactivate) - there is no setStatus(), so illegal transitions are impossible.
 */
@Entity
@Table(name = "enrollment")
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "enrollment_seq")
    @SequenceGenerator(name = "enrollment_seq", sequenceName = "enrollment_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "enrolled_at", nullable = false)
    private Instant enrolledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EnrollmentStatus status;

    protected Enrollment() {
    }

    public Enrollment(Student student, Course course, Instant enrolledAt) {
        this.student = student;
        this.course = course;
        this.enrolledAt = enrolledAt;
        this.status = EnrollmentStatus.ACTIVE;
    }

    public void complete() {
        if (status == EnrollmentStatus.DROPPED) {
            throw new ValidationException("A dropped enrollment cannot be completed");
        }
        this.status = EnrollmentStatus.COMPLETED;
    }

    public void drop() {
        if (status == EnrollmentStatus.COMPLETED) {
            throw new ValidationException("You already completed this course");
        }
        this.status = EnrollmentStatus.DROPPED;
    }

    public void reactivate(Instant when) {
        if (status != EnrollmentStatus.DROPPED) {
            throw new ValidationException("Already enrolled in this course");
        }
        this.status = EnrollmentStatus.ACTIVE;
        this.enrolledAt = when;
    }

    public boolean isActive() {
        return status == EnrollmentStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public Course getCourse() {
        return course;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

}
