package com.conectauce.identidad.domain;

import static com.conectauce.shared.domain.DomainException.Type.FORBIDDEN;
import static com.conectauce.shared.domain.DomainException.Type.RATE_LIMITED;
import static com.conectauce.shared.domain.DomainException.Type.UNAUTHENTICATED;

import com.conectauce.shared.domain.DomainException;

/** Errores del contexto de identidad. Los códigos forman parte del contrato con los clientes. */
public final class IdentityErrors {

    private IdentityErrors() {
    }

    public static DomainException invalidCredentials() {
        return new DomainException(UNAUTHENTICATED, "INVALID_CREDENTIALS", "Correo o contraseña incorrectos");
    }

    public static DomainException accountNotVerified() {
        return new DomainException(FORBIDDEN, "ACCOUNT_NOT_VERIFIED", "Tu cuenta aún no está verificada");
    }

    public static DomainException accountSuspended() {
        return new DomainException(FORBIDDEN, "ACCOUNT_SUSPENDED", "Tu cuenta está suspendida");
    }

    public static DomainException tooManyAttempts() {
        return new DomainException(RATE_LIMITED, "TOO_MANY_ATTEMPTS",
                "Demasiados intentos fallidos. Intenta de nuevo en 15 minutos");
    }

    public static DomainException invalidRefreshToken() {
        return new DomainException(UNAUTHENTICATED, "INVALID_REFRESH_TOKEN",
                "La sesión expiró. Inicia sesión nuevamente");
    }

    public static DomainException sessionNoLongerValid() {
        return new DomainException(UNAUTHENTICATED, "UNAUTHORIZED", "La sesión ya no es válida");
    }

    public static DomainException userNotFound() {
        return new DomainException(com.conectauce.shared.domain.DomainException.Type.NOT_FOUND,
                "USER_NOT_FOUND", "Usuario no encontrado");
    }
}
