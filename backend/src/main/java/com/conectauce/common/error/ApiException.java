package com.conectauce.common.error;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Correo o contraseña incorrectos");
    }

    public static ApiException accountNotVerified() {
        return new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_VERIFIED",
                "Tu cuenta aún no está verificada");
    }

    public static ApiException accountSuspended() {
        return new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED",
                "Tu cuenta está suspendida");
    }

    public static ApiException tooManyAttempts() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                "Demasiados intentos fallidos. Intenta de nuevo en 15 minutos");
    }

    public static ApiException invalidRefreshToken() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                "La sesión expiró. Inicia sesión nuevamente");
    }

    public static ApiException sessionNoLongerValid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                "La sesión ya no es válida");
    }
}
