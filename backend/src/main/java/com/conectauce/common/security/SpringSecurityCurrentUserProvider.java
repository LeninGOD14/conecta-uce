package com.conectauce.common.security;

import com.conectauce.common.error.UnauthorizedException;
import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.repository.AppUserRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SpringSecurityCurrentUserProvider implements CurrentUserProvider {

    private final AppUserRepository appUserRepository;

    public SpringSecurityCurrentUserProvider(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public AppUser requireCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new UnauthorizedException("Debes iniciar sesión para realizar esta operación.");
        }

        String principalName = authentication.getName();
        if (principalName == null || principalName.isBlank()) {
            throw new UnauthorizedException("No se pudo identificar al usuario autenticado.");
        }

        return resolveUser(principalName)
                .orElseThrow(() -> new UnauthorizedException("Usuario autenticado no encontrado."));
    }

    private Optional<AppUser> resolveUser(String principalName) {
        try {
            UUID userId = UUID.fromString(principalName);
            return appUserRepository.findById(userId);
        } catch (IllegalArgumentException ignored) {
            return appUserRepository.findByInstitutionalEmailIgnoreCase(principalName);
        }
    }
}
