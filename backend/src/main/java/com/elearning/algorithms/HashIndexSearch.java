package com.elearning.algorithms;

import com.elearning.query.AdminQueries.StudentRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds a HashMap index once (O(n)); afterwards each lookup computes the hash of the email and jumps
 * straight to the bucket: O(1) on average. Costs extra memory for the index.
 */
public class HashIndexSearch implements StudentSearch {

    private final Map<String, StudentRecord> byEmail;

    public HashIndexSearch(List<StudentRecord> students) {
        byEmail = new HashMap<>(students.size() * 2);
        for (StudentRecord student : students) {
            byEmail.put(student.email(), student);
        }
    }

    @Override
    public String name() {
        return "HashMap index";
    }

    @Override
    public String complexity() {
        return "O(1) average";
    }

    @Override
    public StudentRecord findByEmail(String email) {
        return byEmail.get(email);
    }
}
