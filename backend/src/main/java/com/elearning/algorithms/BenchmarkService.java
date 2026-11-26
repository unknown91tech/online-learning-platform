package com.elearning.algorithms;

import com.elearning.exception.ValidationException;
import com.elearning.query.AdminQueries;
import com.elearning.query.AdminQueries.StudentRecord;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Performance comparison for the presentation: loads all students from the database into memory and
 * times different search and sort algorithms on exactly the same data with System.nanoTime().
 */
@Service
public class BenchmarkService {

    /** Bubble sort is O(n²); above this size it would take too long, so it runs on a sample. */
    static final int BUBBLE_SORT_LIMIT = 3_000;

    public record SearchResult(String algorithm, String complexity, int datasetSize, int lookups,
                               double setupMs, double totalMs, double avgMicrosPerLookup, int found) {
    }

    public record SortResult(String algorithm, String complexity, int itemsSorted, double totalMs, boolean correct) {
    }

    public record BenchmarkReport(int students, int lookups, List<SearchResult> search, List<SortResult> sort,
                                  String note) {
    }

    private final AdminQueries adminQueries;

    public BenchmarkService(AdminQueries adminQueries) {
        this.adminQueries = adminQueries;
    }

    public BenchmarkReport run(int lookups) {
        List<StudentRecord> students = adminQueries.allStudents();
        if (students.size() < 10) {
            throw new ValidationException("Import some students first (Admin -> Excel import) - found only "
                    + students.size());
        }
        int safeLookups = Math.max(10, Math.min(lookups, 5_000));

        // Same random emails for every algorithm; every 10th email does not exist (worst case for linear search)
        Random random = new Random(42);
        List<String> emails = new ArrayList<>(safeLookups);
        for (int i = 0; i < safeLookups; i++) {
            emails.add(i % 10 == 9 ? "missing" + i + "@nowhere.example.org"
                    : students.get(random.nextInt(students.size())).email());
        }

        List<SearchResult> searchResults = new ArrayList<>();
        searchResults.add(timeSearch(() -> new LinearSearch(students), emails, students.size()));
        searchResults.add(timeSearch(() -> new BinarySearch(students), emails, students.size()));
        searchResults.add(timeSearch(() -> new HashIndexSearch(students), emails, students.size()));

        Comparator<StudentRecord> byName = Comparator.comparing(StudentRecord::lastName)
                .thenComparing(StudentRecord::firstName)
                .thenComparingLong(StudentRecord::id);
        List<SortResult> sortResults = new ArrayList<>();
        sortResults.add(timeSort(new BubbleSort<>(), students.subList(0, Math.min(BUBBLE_SORT_LIMIT, students.size())),
                byName));
        sortResults.add(timeSort(new MergeSort<>(), students, byName));
        sortResults.add(timeSort(new JavaListSort<>(), students, byName));

        String note = students.size() > BUBBLE_SORT_LIMIT
                ? "Bubble sort ran on the first " + BUBBLE_SORT_LIMIT + " students only - on all "
                  + students.size() + " it would take roughly " + Math.round(Math.pow(students.size() / (double) BUBBLE_SORT_LIMIT, 2))
                  + "x longer (O(n²))."
                : "All algorithms ran on the full dataset.";
        return new BenchmarkReport(students.size(), safeLookups, searchResults, sortResults, note);
    }

    private interface SearchFactory {
        StudentSearch create();
    }

    private SearchResult timeSearch(SearchFactory factory, List<String> emails, int datasetSize) {
        // warm-up so the JIT compiler has optimised the code before we measure
        StudentSearch warm = factory.create();
        for (int i = 0; i < Math.min(200, emails.size()); i++) {
            warm.findByEmail(emails.get(i));
        }

        long setupStart = System.nanoTime();
        StudentSearch search = factory.create();
        long setupNanos = System.nanoTime() - setupStart;

        int found = 0;
        long start = System.nanoTime();
        for (String email : emails) {
            if (search.findByEmail(email) != null) {
                found++;
            }
        }
        long nanos = System.nanoTime() - start;
        return new SearchResult(search.name(), search.complexity(), datasetSize, emails.size(),
                round(setupNanos / 1e6), round(nanos / 1e6), round(nanos / 1e3 / emails.size()), found);
    }

    private SortResult timeSort(Sorter<StudentRecord> sorter, List<StudentRecord> items,
                                Comparator<StudentRecord> comparator) {
        sorter.sort(items.subList(0, Math.min(500, items.size())), comparator);   // warm-up
        long start = System.nanoTime();
        List<StudentRecord> sorted = sorter.sort(items, comparator);
        long nanos = System.nanoTime() - start;
        boolean correct = true;
        for (int i = 1; i < sorted.size(); i++) {
            if (comparator.compare(sorted.get(i - 1), sorted.get(i)) > 0) {
                correct = false;
                break;
            }
        }
        return new SortResult(sorter.name(), sorter.complexity(), items.size(), round(nanos / 1e6), correct);
    }

    private static double round(double value) {
        return Math.round(value * 1000) / 1000.0;
    }
}
