package com.conectauce.moderacion.interfaces.rest;

import com.conectauce.moderacion.domain.model.ContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateReportRequest(
        @NotNull(message = "El identificador del contenido es obligatorio") UUID contentId,
        @NotNull(message = "El tipo de contenido es obligatorio") ContentType contentType,
        UUID targetAuthorId,
        @NotBlank(message = "El motivo del reporte es obligatorio")
        @Size(min = 5, max = 500, message = "El motivo debe tener entre 5 y 500 caracteres")
        String reason) {
}
