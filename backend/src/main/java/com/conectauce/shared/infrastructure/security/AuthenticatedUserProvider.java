package com.conectauce.shared.infrastructure.security;

import com.conectauce.shared.domain.DomainException;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Utilidad compartida para obtener la identidad del usuario autenticado (claim {@code sub} y rol)
 * desde cualquier contexto delimitado sin depender del módulo {@code identidad}.
 */
@Component
public class AuthenticatedUserProvider {

    public UUID currentUserId() {
        Jwt jwt = requireJwt();
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(DomainException.Type.UNAUTHENTICATED, "UNAUTHORIZED",
                    "El token no contiene un identificador de usuario válido");
        }
    }

    public String currentUserRole() {
        Authentication auth = requireAuthentication();
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null && authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElse("STUDENT");
    }

    private Authentication requireAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new DomainException(DomainException.Type.UNAUTHENTICATED, "UNAUTHORIZED",
                    "Debes iniciar sesión");
        }
        return auth;
    }

    private Jwt requireJwt() {
        Authentication auth = requireAuthentication();
        if (auth.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new DomainException(DomainException.Type.UNAUTHENTICATED, "UNAUTHORIZED",
                "Token de autenticación inválido");
    }
}
