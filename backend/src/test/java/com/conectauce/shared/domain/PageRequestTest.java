package com.conectauce.shared.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import org.junit.jupiter.api.Test;

class PageRequestTest {

    private static final Set<String> ALLOWED_FIELDS = Set.of("createdAt", "title");

    private static DomainException errorOf(Runnable action) {
        return assertThrows(DomainException.class, action::run);
    }

    @Test
    void shouldApplyDefaultsWhenPageAndSizeAreMissing() {
        PageRequest request = PageRequest.of(null, null, null, ALLOWED_FIELDS);

        assertEquals(0, request.page());
        assertEquals(PageRequest.DEFAULT_SIZE, request.size());
        assertNull(request.sortField());
        assertEquals(PageRequest.SortDirection.ASC, request.sortDirection());
    }

    @Test
    void shouldParseSortFieldAndDirection() {
        PageRequest request = PageRequest.of(1, 10, "createdAt,desc", ALLOWED_FIELDS);

        assertEquals("createdAt", request.sortField());
        assertEquals(PageRequest.SortDirection.DESC, request.sortDirection());
    }

    @Test
    void shouldDefaultToAscendingWhenDirectionIsOmitted() {
        PageRequest request = PageRequest.of(0, 10, "title", ALLOWED_FIELDS);

        assertEquals(PageRequest.SortDirection.ASC, request.sortDirection());
    }

    @Test
    void shouldRejectNegativePage() {
        assertEquals("INVALID_PAGE", errorOf(() -> PageRequest.of(-1, 10, null, ALLOWED_FIELDS)).getCode());
    }

    @Test
    void shouldRejectSizeOutOfBounds() {
        assertEquals("INVALID_SIZE", errorOf(() -> PageRequest.of(0, 0, null, ALLOWED_FIELDS)).getCode());
        assertEquals("INVALID_SIZE",
                errorOf(() -> PageRequest.of(0, PageRequest.MAX_SIZE + 1, null, ALLOWED_FIELDS)).getCode());
    }

    @Test
    void shouldRejectSortFieldNotAllowed() {
        assertEquals("INVALID_SORT_FIELD",
                errorOf(() -> PageRequest.of(0, 10, "password", ALLOWED_FIELDS)).getCode());
    }

    @Test
    void shouldRejectInvalidSortDirection() {
        assertEquals("INVALID_SORT_DIRECTION",
                errorOf(() -> PageRequest.of(0, 10, "createdAt,upwards", ALLOWED_FIELDS)).getCode());
    }
}
