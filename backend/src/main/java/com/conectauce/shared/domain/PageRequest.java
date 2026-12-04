package com.conectauce.shared.domain;

import java.util.Set;

/**
 * Parámetros de paginación ya validados (page, size, sort). Un único mecanismo reutilizable
 * desde cualquier contexto; cada caso de uso define qué campos admite ordenar.
 */
public record PageRequest(int page, int size, String sortField, SortDirection sortDirection) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 50;

    public enum SortDirection {
        ASC, DESC
    }

    /**
     * Valida y normaliza los parámetros crudos de la petición HTTP.
     *
     * @param sort             {@code "campo"} o {@code "campo,asc|desc"}; {@code null} para el orden por defecto
     * @param allowedSortFields campos por los que el recurso permite ordenar
     */
    public static PageRequest of(Integer page, Integer size, String sort, Set<String> allowedSortFields) {
        int resolvedPage = page == null ? 0 : page;
        if (resolvedPage < 0) {
            throw PaginationErrors.invalidPage();
        }

        int resolvedSize = size == null ? DEFAULT_SIZE : size;
        if (resolvedSize < 1 || resolvedSize > MAX_SIZE) {
            throw PaginationErrors.invalidSize(MAX_SIZE);
        }

        if (sort == null || sort.isBlank()) {
            return new PageRequest(resolvedPage, resolvedSize, null, SortDirection.ASC);
        }

        String[] parts = sort.split(",", 2);
        String field = parts[0].trim();
        if (!allowedSortFields.contains(field)) {
            throw PaginationErrors.invalidSortField(field, allowedSortFields);
        }

        SortDirection direction = SortDirection.ASC;
        if (parts.length == 2) {
            String rawDirection = parts[1].trim();
            if (rawDirection.equalsIgnoreCase("desc")) {
                direction = SortDirection.DESC;
            } else if (!rawDirection.equalsIgnoreCase("asc")) {
                throw PaginationErrors.invalidSortDirection(rawDirection);
            }
        }

        return new PageRequest(resolvedPage, resolvedSize, field, direction);
    }
}
