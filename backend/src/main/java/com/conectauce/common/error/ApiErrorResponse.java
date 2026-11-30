package com.conectauce.common.error;

import java.time.Instant;
import java.util.List;

/**
 * Contrato uniforme de errores de la API REST según docs/ARCHITECTURE.md.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldErrorDetail> fieldErrors) {

    public static ApiErrorResponse of(int status, String code, String message, String path) {
        return new ApiErrorResponse(Instant.now(), status, code, message, path, List.of());
    }

    public static ApiErrorResponse of(
            int status, String code, String message, String path, List<FieldErrorDetail> fieldErrors) {
        return new ApiErrorResponse(Instant.now(), status, code, message, path, fieldErrors);
    }
}
