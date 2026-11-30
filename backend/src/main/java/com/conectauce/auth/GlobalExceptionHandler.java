package com.conectauce.auth;

import com.conectauce.auth.exception.AccountAccessDeniedException;
import com.conectauce.auth.exception.InvalidCredentialsException;
import com.conectauce.common.error.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.ObjectMapper;
/**
 * Centraliza la traducción de excepciones del dominio de autenticación a respuestas HTTP
 * coherentes con el contrato de la API.
 */
@RestControllerAdvice("authGlobalExceptionHandler")
public class GlobalExceptionHandler {

    private final ObjectMapper objectMapper;

    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public void handleInvalidCredentials(HttpServletRequest request,
                                         HttpServletResponse response,
                                         InvalidCredentialsException ex) throws IOException {
        // Usa la URI del request para el path del error
        writeError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(AccountAccessDeniedException.class)
    public void handleAccountAccessDenied(HttpServletRequest request,
                                          HttpServletResponse response,
                                          AccountAccessDeniedException ex) throws IOException {
        writeError(response, HttpStatus.FORBIDDEN, ex.getCode(),
                ex.getMessage(), request.getRequestURI());
    }

    private void writeError(HttpServletResponse response,
                            HttpStatus status,
                            String code,
                            String message,
                            String path) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiErrorResponse body = ApiErrorResponse.of(status.value(), code, message, path);
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}