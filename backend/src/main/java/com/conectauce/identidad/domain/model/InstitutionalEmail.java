package com.conectauce.identidad.domain.model;

import java.util.Locale;
import java.util.regex.Pattern;

/** RN-01: solo se admiten correos del dominio institucional {@code @uce.edu.ec}. */
public final class InstitutionalEmail {

    /** Expresión sin anclas para poder reutilizarla en anotaciones de validación. */
    public static final String REGEX = "[A-Za-z0-9._%+-]+@uce\\.edu\\.ec";

    private static final Pattern PATTERN = Pattern.compile(REGEX);

    private InstitutionalEmail() {
    }

    public static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    public static boolean isValid(String email) {
        return email != null && PATTERN.matcher(email).matches();
    }
}
