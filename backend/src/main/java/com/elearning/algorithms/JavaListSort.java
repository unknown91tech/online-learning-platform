package com.elearning.algorithms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Java's built-in List.sort (TimSort: merge sort + insertion sort, very fast on partly sorted data). */
public class JavaListSort<T> implements Sorter<T> {

    @Override
    public String name() {
        return "Java List.sort (TimSort)";
    }

    @Override
    public String complexity() {
        return "O(n log n)";
    }

    @Override
    public List<T> sort(List<T> input, Comparator<? super T> comparator) {
        List<T> list = new ArrayList<>(input);
        list.sort(comparator);
        return list;
    }
}
