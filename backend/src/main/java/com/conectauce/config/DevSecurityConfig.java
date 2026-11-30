package com.conectauce.config;

import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.repository.AppUserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Configuración exclusivamente para desarrollo local ({@code SPRING_PROFILES_ACTIVE=dev})
 * mientras el módulo de login (#1) está en construcción.
 */
@Configuration
@Profile("dev")
public class DevSecurityConfig {

    public static final String DEV_USER_EMAIL = "dev.clasificados@uce.edu.ec";

    @Bean
    ApplicationRunner seedDevUser(AppUserRepository appUserRepository) {
        return args -> appUserRepository.findByInstitutionalEmailIgnoreCase(DEV_USER_EMAIL)
                .orElseGet(() -> {
                    AppUser user = new AppUser(
                            null,
                            DEV_USER_EMAIL,
                            "{noop}dev-only-not-for-production",
                            "Estudiante Demo UCE");
                    user.setFaculty("Facultad de Ingeniería y Ciencias Aplicadas");
                    user.setCareer("Ingeniería de Software");
                    user.setEmailVerified(true);
                    user.setAccountStatus("ACTIVE");
                    return appUserRepository.save(user);
                });
    }

    @Bean
    DevAuthenticationFilter devAuthenticationFilter() {
        return new DevAuthenticationFilter(DEV_USER_EMAIL);
    }

    @Bean
    FilterRegistrationBean<DevAuthenticationFilter> devAuthenticationFilterRegistration(
            DevAuthenticationFilter filter) {
        FilterRegistrationBean<DevAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
