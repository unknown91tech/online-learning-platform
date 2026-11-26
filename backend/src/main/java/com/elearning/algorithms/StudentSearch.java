package com.elearning.algorithms;

import com.elearning.query.AdminQueries.StudentRecord;

/**
 * INTERFACE: one contract, several search algorithms. The benchmark loop calls findByEmail() without
 * knowing which algorithm it is running (polymorphism), so the comparison is fair and a new
 * algorithm only needs a new class.
 */
public interface StudentSearch {

    /** Name shown in the benchmark table. */
    String name();

    /** Big-O complexity of one lookup. */
    String complexity();

    /** Returns the student with this email, or null. */
    StudentRecord findByEmail(String email);
}
