package com.elearning.model;

import com.elearning.common.Validate;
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

@Entity
@Table(name = "assignment")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "assignment_seq")
    @SequenceGenerator(name = "assignment_seq", sequenceName = "assignment_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Instant deadline;

    @Column(name = "max_points", nullable = false)
    private int maxPoints;

    protected Assignment() {
    }

    Assignment(Course course, String title, String description, Instant deadline, int maxPoints) {
        this.course = course;
        this.deadline = deadline;
        setDetails(title, description, maxPoints);
    }

    /** Changes the assignment; the deadline must stay inside the course period. */
    public void update(String title, String description, Instant deadline, int maxPoints) {
        course.requireDeadlineInsideCourse(deadline);
        this.deadline = deadline;
        setDetails(title, description, maxPoints);
    }

    private void setDetails(String title, String description, int maxPoints) {
        this.title = Validate.text(title, "Assignment title", 200);
        this.description = Validate.optionalText(description, "Description", 5000);
        this.maxPoints = Validate.range(maxPoints, 1, 1000, "Max points");
    }

    public boolean isPastDeadline(Instant moment) {
        return moment.isAfter(deadline);
    }

    /** Minimum points needed to pass, based on the course pass mark (rounded up). */
    public int getPassPoints() {
        return (int) Math.ceil(maxPoints * course.getPassMarkPercent() / 100.0);
    }

    public Long getId() {
        return id;
    }

    public Course getCourse() {
        return course;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Instant getDeadline() {
        return deadline;
    }

    public int getMaxPoints() {
        return maxPoints;
    }
}
