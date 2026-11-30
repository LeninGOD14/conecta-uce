package com.conectauce.clasificados.dto;

import com.conectauce.clasificados.model.ClassifiedCategory;
import com.conectauce.clasificados.model.ClassifiedStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateClassifiedRequest(
        @NotBlank(message = "El título es obligatorio.")
        @Size(min = 3, max = 150, message = "El título debe tener entre 3 y 150 caracteres.")
        String title,

        @NotBlank(message = "La descripción es obligatoria.")
        @Size(min = 10, max = 4000, message = "La descripción debe tener entre 10 y 4000 caracteres.")
        String description,

        @NotNull(message = "La categoría es obligatoria.")
        ClassifiedCategory category,

        @NotNull(message = "El precio es obligatorio.")
        @DecimalMin(value = "0.00", message = "El precio no puede ser negativo.")
        @Digits(integer = 8, fraction = 2, message = "El precio debe tener hasta 8 dígitos enteros y 2 decimales.")
        BigDecimal price,

        ClassifiedStatus status) {
}
