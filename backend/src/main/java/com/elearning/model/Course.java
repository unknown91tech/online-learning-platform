package com.elearning.model;

import com.elearning.common.AppTime;
import com.elearning.common.Validate;
import com.elearning.exception.ValidationException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A course HAS modules and assignments (COMPOSITION, not inheritance: a module is part of a course,
 * not a kind of course). Deleting a course deletes its modules, lessons and assignments.
 */
@Entity
@Table(name = "course")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "course_seq")
    @SequenceGenerator(name = "course_seq", sequenceName = "course_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 80)
    private String category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instructor_id", nullable = false)
    private Instructor instructor;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** An assignment counts as passed when the grade reaches this percentage of its max points. */
    @Column(name = "pass_mark_percent", nullable = false)
    private int passMarkPercent = 50;

    /** Archived = hidden from the catalog and closed for enrollment; enrolled students keep their access. */
    @Column(nullable = false)
    private boolean archived;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<CourseModule> modules = new ArrayList<>();

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("deadline ASC")
    private List<Assignment> assignments = new ArrayList<>();

    protected Course() {
    }

    public Course(String title, String description, String category, Instructor instructor,
                  LocalDate startDate, LocalDate endDate, int passMarkPercent) {
        this.instructor = Validate.notNull(instructor, "Instructor");
        update(title, description, category, startDate, endDate, passMarkPercent);
    }

    /**
     * Changes the course details. Validation: end date not before start date, and existing
     * assignment deadlines must still fall inside the new course period.
     */
    public void update(String title, String description, String category,
                       LocalDate startDate, LocalDate endDate, int passMarkPercent) {
        Validate.dateRange(startDate, endDate);
        this.title = Validate.text(title, "Title", 200);
        this.description = Validate.optionalText(description, "Description", 5000);
        this.category = Validate.text(category, "Category", 80);
        this.passMarkPercent = Validate.range(passMarkPercent, 1, 100, "Pass mark (%)");
        LocalDate oldStart = this.startDate;
        LocalDate oldEnd = this.endDate;
        this.startDate = startDate;
        this.endDate = endDate;
        for (Assignment assignment : assignments) {
            if (!isInsideCoursePeriod(assignment.getDeadline())) {
                this.startDate = oldStart;
                this.endDate = oldEnd;
                throw new ValidationException("Assignment '" + assignment.getTitle()
                        + "' has a deadline outside the new course dates. Move the deadline first.");
            }
        }
    }

    /** Time-range rule: deadlines must lie between the course start and end date (inclusive). */
    public boolean isInsideCoursePeriod(Instant moment) {
        LocalDate day = AppTime.toDate(moment);
        return !day.isBefore(startDate) && !day.isAfter(endDate);
    }

    public void requireDeadlineInsideCourse(Instant deadline) {
        Validate.notNull(deadline, "Deadline");
        if (!isInsideCoursePeriod(deadline)) {
            throw new ValidationException("Deadline must be between the course start (" + startDate
                    + ") and end date (" + endDate + ")");
        }
    }

    public boolean hasEnded() {
        return AppTime.today().isAfter(endDate);
    }

    /**
     * Takes the course out of the catalog without deleting anything (used instead of deleting a course
     * that still has students). Like Enrollment, the state only changes through these two methods.
     */
    public void archive() {
        if (archived) {
            throw new ValidationException("This course is already archived");
        }
        archived = true;
    }

    public void restore() {
        if (!archived) {
            throw new ValidationException("This course is not archived");
        }
        archived = false;
    }

    public boolean isArchived() {
        return archived;
    }

    public boolean isTaughtBy(Long instructorId) {
        return instructor.getId().equals(instructorId);
    }

    public CourseModule addModule(String title) {
        int nextIndex = modules.size() + 1;
        CourseModule module = new CourseModule(this, title, nextIndex);
        modules.add(module);
        return module;
    }

    public Assignment addAssignment(String title, String description, Instant deadline, int maxPoints) {
        requireDeadlineInsideCourse(deadline);
        Assignment assignment = new Assignment(this, title, description, deadline, maxPoints);
        assignments.add(assignment);
        return assignment;
    }

    public void removeModule(CourseModule module) {
        modules.remove(module);
        for (int i = 0; i < modules.size(); i++) {
            modules.get(i).setOrderIndex(i + 1);
        }
    }

    public void removeAssignment(Assignment assignment) {
        assignments.remove(assignment);
    }

    public int getLessonCount() {
        return modules.stream().mapToInt(m -> m.getLessons().size()).sum();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public Instructor getInstructor() {
        return instructor;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public int getPassMarkPercent() {
        return passMarkPercent;
    }


    public List<CourseModule> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public List<Assignment> getAssignments() {
        return Collections.unmodifiableList(assignments);
    }
}
