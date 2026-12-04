package com.conectauce.foro.domain;

import static com.conectauce.shared.domain.DomainException.Type.FORBIDDEN;
import static com.conectauce.shared.domain.DomainException.Type.NOT_FOUND;
import static com.conectauce.shared.domain.DomainException.Type.VALIDATION;

import com.conectauce.shared.domain.DomainException;

/** Errores del contexto de foro. Los códigos forman parte del contrato con los clientes. */
public final class ForoErrors {

    private ForoErrors() {
    }

    /** RN-03: una pregunta no puede publicarse sin categoría. */
    public static DomainException categoryRequired() {
        return new DomainException(VALIDATION, "CATEGORY_REQUIRED", "La pregunta debe tener una categoría");
    }

    public static DomainException categoryNotFound() {
        return new DomainException(NOT_FOUND, "CATEGORY_NOT_FOUND", "La categoría no existe");
    }

    public static DomainException questionNotFound() {
        return new DomainException(NOT_FOUND, "QUESTION_NOT_FOUND", "La pregunta no existe");
    }

    public static DomainException notQuestionAuthor() {
        return new DomainException(FORBIDDEN, "NOT_QUESTION_AUTHOR",
                "Solo quien publicó la pregunta puede modificarla");
    }
}
