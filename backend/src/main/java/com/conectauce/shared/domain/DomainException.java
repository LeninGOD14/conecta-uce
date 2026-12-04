package com.conectauce.shared.domain;

/**
 * Error de negocio. No conoce HTTP: la capa de interfaces traduce {@link Type} al código de estado.
 * Cada contexto define sus propias fábricas (por ejemplo, {@code IdentityErrors}).
 */
public class DomainException extends RuntimeException {

    public enum Type {
        UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT, RATE_LIMITED, VALIDATION
    }

    private final Type type;
    private final String code;

    public DomainException(Type type, String code, String message) {
        super(message);
        this.type = type;
        this.code = code;
    }

    public Type getType() {
        return type;
    }

    /** Código estable en MAYÚSCULAS que consumen los clientes, por ejemplo {@code INVALID_CREDENTIALS}. */
    public String getCode() {
        return code;
    }
}
