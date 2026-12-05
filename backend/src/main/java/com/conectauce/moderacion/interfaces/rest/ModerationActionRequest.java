package com.conectauce.moderacion.interfaces.rest;

import com.conectauce.moderacion.domain.model.ModerationAction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ModerationActionRequest(
        @NotNull(message = "La acción de moderación es obligatoria") ModerationAction action,
        UUID targetUserId,
        @NotBlank(message = "El motivo de la acción es obligatorio")
        @Size(min = 5, max = 500, message = "El motivo debe tener entre 5 y 500 caracteres")
        String reason) {
}
