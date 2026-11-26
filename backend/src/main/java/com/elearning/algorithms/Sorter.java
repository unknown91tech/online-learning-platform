package com.elearning.algorithms;

import java.util.Comparator;
import java.util.List;

/** INTERFACE for sorting algorithms. Implementations return a new sorted list and leave the input unchanged. */
public interface Sorter<T> {

    String name();

    String complexity();

    List<T> sort(List<T> input, Comparator<? super T> comparator);
}
