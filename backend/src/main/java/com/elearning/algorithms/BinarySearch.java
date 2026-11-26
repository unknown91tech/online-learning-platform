package com.elearning.algorithms;

import com.elearning.query.AdminQueries.StudentRecord;

import java.util.Comparator;
import java.util.List;

/**
 * Sorts the students by email once (O(n log n), using our own MergeSort), then halves the search
 * range at every step: O(log n) per lookup. 10,000 students need at most 14 comparisons.
 */
public class BinarySearch implements StudentSearch {

    private final List<StudentRecord> sortedByEmail;

    public BinarySearch(List<StudentRecord> students) {
        this.sortedByEmail = new MergeSort<StudentRecord>().sort(students, Comparator.comparing(StudentRecord::email));
    }

    @Override
    public String name() {
        return "Binary search (sorted list)";
    }

    @Override
    public String complexity() {
        return "O(log n)";
    }

    @Override
    public StudentRecord findByEmail(String email) {
        int low = 0;
        int high = sortedByEmail.size() - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;          // avoids int overflow of (low + high) / 2
            StudentRecord candidate = sortedByEmail.get(mid);
            int cmp = candidate.email().compareTo(email);
            if (cmp == 0) {
                return candidate;
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null;
    }
}
