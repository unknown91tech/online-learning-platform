package com.elearning.algorithms;

import com.elearning.query.AdminQueries.StudentRecord;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AlgorithmsTest {

    private static List<StudentRecord> students(int n) {
        Random random = new Random(1);
        List<StudentRecord> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new StudentRecord(i, "First" + random.nextInt(50), "Last" + random.nextInt(50),
                    "student" + i + "@test.org"));
        }
        return list;
    }

    @Test
    void allSearchAlgorithmsReturnTheSameResults() {
        List<StudentRecord> data = students(2_000);
        List<StudentSearch> searches = List.of(new LinearSearch(data), new BinarySearch(data), new HashIndexSearch(data));
        for (StudentSearch search : searches) {
            assertEquals(1234, search.findByEmail("student1234@test.org").id(), search.name());
            assertEquals(0, search.findByEmail("student0@test.org").id(), search.name());
            assertNull(search.findByEmail("nobody@test.org"), search.name());
        }
    }

    @Test
    void allSortersMatchJavaSort() {
        List<StudentRecord> data = students(1_500);
        Comparator<StudentRecord> byName = Comparator.comparing(StudentRecord::lastName)
                .thenComparing(StudentRecord::firstName).thenComparingLong(StudentRecord::id);
        List<StudentRecord> expected = new ArrayList<>(data);
        expected.sort(byName);
        assertEquals(expected, new BubbleSort<StudentRecord>().sort(data, byName));
        assertEquals(expected, new MergeSort<StudentRecord>().sort(data, byName));
        assertEquals(expected, new JavaListSort<StudentRecord>().sort(data, byName));
    }

    @Test
    void sortersHandleEmptyAndSingleLists() {
        Comparator<Integer> natural = Comparator.naturalOrder();
        assertEquals(List.of(), new MergeSort<Integer>().sort(List.of(), natural));
        assertEquals(List.of(7), new BubbleSort<Integer>().sort(List.of(7), natural));
    }
}
