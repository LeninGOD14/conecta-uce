package com.conectauce.foro.interfaces.rest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ForumQuestionRequest(
        @NotNull(message = "La categoría es obligatoria")
        UUID categoryId,

        @NotBlank(message = "El título es obligatorio")
        @Size(max = 180, message = "El título no puede superar 180 caracteres")
        String title,

        @NotBlank(message = "El contenido es obligatorio")
        @Size(max = 5000, message = "El contenido no puede superar 5000 caracteres")
        String content) {
}
