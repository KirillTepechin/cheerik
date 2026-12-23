package com.example.cheerik.util;

import java.util.List;
import java.util.stream.IntStream;

public final class PageUtils {
    public static final int MAX_PAGE_SIZE = 50;

    private PageUtils() {
    }

    public static int page(int page) {
        return Math.max(1, page);
    }

    public static int size(int size) {
        return Math.min(Math.max(1, size), MAX_PAGE_SIZE);
    }

    public static List<Integer> pageNumbers(int totalPages) {
        return IntStream.rangeClosed(1, totalPages).boxed().toList();
    }
}
