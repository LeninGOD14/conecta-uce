package com.conectauce.identidad.interfaces.rest;

import com.conectauce.identidad.domain.model.UserRole;
import jakarta.validation.constraints.NotNull;

public record ChangeUserRoleRequest(
        @NotNull(message = "El rol es obligatorio") UserRole role) {
}
