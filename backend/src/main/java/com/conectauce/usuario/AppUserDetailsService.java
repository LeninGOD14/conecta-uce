package com.conectauce.usuario;

import java.util.List;
import java.util.Locale;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Carga usuarios institucionales desde PostgreSQL para la integración con Spring Security.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public AppUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        AppUser user = appUserRepository.findByInstitutionalEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        boolean enabled = user.getAccountStatus() == AccountStatus.ACTIVE && user.isEmailVerified();
        boolean accountNonLocked = user.getAccountStatus() != AccountStatus.SUSPENDED
                && user.getAccountStatus() != AccountStatus.DELETED;

        return User.withUsername(user.getInstitutionalEmail())
                .password(user.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                .disabled(!enabled)
                .accountLocked(!accountNonLocked)
                .build();
    }
}
