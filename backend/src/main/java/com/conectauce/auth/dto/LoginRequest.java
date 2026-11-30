package com.conectauce.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record LoginRequest(
        @NotBlank(message = "El correo institucional es obligatorio")
        @Size(max = 254, message = "El correo es demasiado largo")
        @Pattern(regexp = INSTITUTIONAL_EMAIL, message = "Solo se permiten correos @uce.edu.ec")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 72, message = "La contraseña no puede superar 72 caracteres")
        String password) {

    /** RN-01: solo correos del dominio institucional. Acepta cadena vacía para no duplicar el error de NotBlank. */
    public static final String INSTITUTIONAL_EMAIL = "^$|^[A-Za-z0-9._%+-]+@uce\\.edu\\.ec$";

    public LoginRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
