package com.conectauce.shared.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PageTest {

    @Test
    void shouldComputeTotalPages() {
        PageRequest request = PageRequest.of(0, 10, null, Set.of());

        Page<String> page = Page.of(List.of("a", "b"), request, 25);

        assertEquals(0, page.page());
        assertEquals(10, page.size());
        assertEquals(25, page.totalItems());
        assertEquals(3, page.totalPages());
    }

    @Test
    void shouldMapItemsKeepingPagination() {
        PageRequest request = PageRequest.of(1, 5, null, Set.of());
        Page<Integer> page = Page.of(List.of(1, 2, 3), request, 8);

        Page<String> mapped = page.map(value -> "n" + value);

        assertEquals(List.of("n1", "n2", "n3"), mapped.items());
        assertEquals(page.page(), mapped.page());
        assertEquals(page.totalPages(), mapped.totalPages());
    }
}
