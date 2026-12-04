package com.conectauce.shared.domain;

import static com.conectauce.shared.domain.DomainException.Type.VALIDATION;

import java.util.Set;

/** Errores de paginación compartidos por todos los contextos. */
public final class PaginationErrors {

    private PaginationErrors() {
    }

    public static DomainException invalidPage() {
        return new DomainException(VALIDATION, "INVALID_PAGE", "El número de página no puede ser negativo");
    }

    public static DomainException invalidSize(int maxSize) {
        return new DomainException(VALIDATION, "INVALID_SIZE",
                "El tamaño de página debe estar entre 1 y " + maxSize);
    }

    public static DomainException invalidSortField(String field, Set<String> allowedFields) {
        return new DomainException(VALIDATION, "INVALID_SORT_FIELD",
                "No se puede ordenar por '" + field + "'. Campos permitidos: " + String.join(", ", allowedFields));
    }

    public static DomainException invalidSortDirection(String direction) {
        return new DomainException(VALIDATION, "INVALID_SORT_DIRECTION",
                "La dirección de orden debe ser 'asc' o 'desc', no '" + direction + "'");
    }
}
