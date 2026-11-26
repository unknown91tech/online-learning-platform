package com.elearning.algorithms;

import com.elearning.query.AdminQueries.StudentRecord;

import java.util.List;

/** Checks every student one after the other. Simple, no preparation, but O(n) per lookup. */
public class LinearSearch implements StudentSearch {

    private final List<StudentRecord> students;

    public LinearSearch(List<StudentRecord> students) {
        this.students = students;
    }

    @Override
    public String name() {
        return "Linear search (ArrayList)";
    }

    @Override
    public String complexity() {
        return "O(n)";
    }

    @Override
    public StudentRecord findByEmail(String email) {
        for (StudentRecord student : students) {
            if (student.email().equals(email)) {
                return student;
            }
        }
        return null;
    }
}
