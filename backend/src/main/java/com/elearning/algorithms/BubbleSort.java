package com.elearning.algorithms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Bubble sort (as in the lecture's SortList example): swaps neighbours until nothing moves.
 * O(n^2) comparisons - fine for 100 items, far too slow for 10,000.
 */
public class BubbleSort<T> implements Sorter<T> {

    @Override
    public String name() {
        return "Bubble sort";
    }

    @Override
    public String complexity() {
        return "O(n²)";
    }

    @Override
    public List<T> sort(List<T> input, Comparator<? super T> comparator) {
        List<T> list = new ArrayList<>(input);
        int n = list.size();
        for (int i = 0; i < n - 1; i++) {
            boolean swapped = false;
            for (int j = 0; j < n - 1 - i; j++) {
                if (comparator.compare(list.get(j), list.get(j + 1)) > 0) {
                    T tmp = list.get(j);
                    list.set(j, list.get(j + 1));
                    list.set(j + 1, tmp);
                    swapped = true;
                }
            }
            if (!swapped) {
                break;   // already sorted
            }
        }
        return list;
    }
}
