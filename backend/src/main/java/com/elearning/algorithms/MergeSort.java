package com.elearning.algorithms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Merge sort, implemented by hand: split the list in halves, sort each half recursively, then merge the
 * two sorted halves. Always O(n log n) and stable (equal elements keep their order).
 */
public class MergeSort<T> implements Sorter<T> {

    @Override
    public String name() {
        return "Merge sort (own implementation)";
    }

    @Override
    public String complexity() {
        return "O(n log n)";
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<T> sort(List<T> input, Comparator<? super T> comparator) {
        Object[] items = input.toArray();
        Object[] buffer = new Object[items.length];
        mergeSort(items, buffer, 0, items.length, (Comparator<Object>) comparator);
        List<T> result = new ArrayList<>(items.length);
        for (Object item : items) {
            result.add((T) item);
        }
        return result;
    }

    private void mergeSort(Object[] a, Object[] buffer, int from, int to, Comparator<Object> cmp) {
        if (to - from < 2) {
            return;
        }
        int mid = (from + to) >>> 1;
        mergeSort(a, buffer, from, mid, cmp);
        mergeSort(a, buffer, mid, to, cmp);
        int i = from;
        int j = mid;
        int k = from;
        while (i < mid && j < to) {
            buffer[k++] = cmp.compare(a[i], a[j]) <= 0 ? a[i++] : a[j++];
        }
        while (i < mid) {
            buffer[k++] = a[i++];
        }
        while (j < to) {
            buffer[k++] = a[j++];
        }
        System.arraycopy(buffer, from, a, from, to - from);
    }
}
