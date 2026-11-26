package com.elearning.common;

import java.util.List;

/** One page of results plus the information the UI needs for paging controls. */
public record PageResult<T>(List<T> items, long total, int page, int size) {

    public int totalPages() {
        return size == 0 ? 0 : (int) Math.ceil((double) total / size);
    }
}
