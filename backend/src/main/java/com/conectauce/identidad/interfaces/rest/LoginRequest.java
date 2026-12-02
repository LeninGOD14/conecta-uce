package com.conectauce.identidad.interfaces.rest;

import com.conectauce.identidad.domain.model.InstitutionalEmail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El correo institucional es obligatorio")
        @Size(max = 254, message = "El correo es demasiado largo")
        // Acepta cadena vacía para no duplicar el error de NotBlank.
        @Pattern(regexp = "^$|^" + InstitutionalEmail.REGEX + "$", message = "Solo se permiten correos @uce.edu.ec")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 72, message = "La contraseña no puede superar 72 caracteres")
        String password) {

    public LoginRequest {
        email = InstitutionalEmail.normalize(email);
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
