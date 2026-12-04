package com.conectauce.shared.interfaces.rest;

import com.conectauce.shared.domain.Page;
import java.util.List;
import java.util.function.Function;

/** Formato uniforme de listados paginados definido en docs/ARCHITECTURE.md. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.items(), page.page(), page.size(), page.totalItems(), page.totalPages());
    }

    public static <T, R> PageResponse<R> from(Page<T> page, Function<T, R> mapper) {
        return from(page.map(mapper));
    }
}
