package com.conectauce.moderacion.domain;

import static com.conectauce.shared.domain.DomainException.Type.CONFLICT;
import static com.conectauce.shared.domain.DomainException.Type.NOT_FOUND;

import com.conectauce.shared.domain.DomainException;

/** Errores de negocio del contexto de Moderación (BC-05). */
public final class ModerationErrors {

    private ModerationErrors() {
    }

    public static DomainException duplicateReport() {
        return new DomainException(CONFLICT, "DUPLICATE_REPORT",
                "Ya reportaste este contenido anteriormente");
    }

    public static DomainException reportNotFound() {
        return new DomainException(NOT_FOUND, "REPORT_NOT_FOUND",
                "Reporte de contenido no encontrado");
    }

    public static DomainException reportAlreadyReviewed() {
        return new DomainException(CONFLICT, "REPORT_ALREADY_REVIEWED",
                "Este reporte ya fue revisado");
    }

    public static DomainException targetUserRequired() {
        return new DomainException(CONFLICT, "TARGET_USER_REQUIRED",
                "Se requiere el identificador del usuario a suspender");
    }
}
