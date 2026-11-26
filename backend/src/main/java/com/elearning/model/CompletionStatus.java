package com.elearning.model;

/**
 * Result of the certificate-eligibility query for one student in one course.
 * The rule itself is plain Java, so it is easy to unit test and explain:
 * a course is complete when it has content, every lesson is done and every assignment is passed.
 */
public record CompletionStatus(long totalLessons, long completedLessons,
                               long totalAssignments, long passedAssignments) {

    public boolean isComplete() {
        boolean hasContent = totalLessons + totalAssignments > 0;
        return hasContent
                && completedLessons >= totalLessons
                && passedAssignments >= totalAssignments;
    }

    public int lessonPercent() {
        return totalLessons == 0 ? 0 : (int) Math.round(completedLessons * 100.0 / totalLessons);
    }
}
