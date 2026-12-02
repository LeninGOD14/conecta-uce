package com.conectauce.shared.interfaces.rest;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Formato uniforme de error definido en docs/ARCHITECTURE.md. */
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(HttpStatus status, String code, String message, String path) {
        return of(status, code, message, path, Map.of());
    }

    public static ApiError of(HttpStatus status, String code, String message, String path,
            Map<String, String> fieldErrors) {
        return new ApiError(Instant.now(), status.value(), code, message, path, fieldErrors);
    }
}
