package com.conectauce.config;

import com.conectauce.auth.dto.LoginRequest;
import com.conectauce.usuario.model.AccountStatus;
import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.repository.AppUserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea un usuario de prueba verificado. Solo existe con el perfil "dev". */
@Component
@Profile("dev")
public class DevUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevUserSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public DevUserSeeder(AppUserRepository users, PasswordEncoder passwordEncoder,
            @Value("${app.dev-user.email}") String email,
            @Value("${app.dev-user.password}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!email.matches(LoginRequest.INSTITUTIONAL_EMAIL) || email.isEmpty()) {
            throw new IllegalStateException("El usuario de desarrollo debe usar un correo @uce.edu.ec");
        }
        if (users.findByInstitutionalEmailIgnoreCase(email).isPresent()) {
            return;
        }
        users.save(new AppUser(email, passwordEncoder.encode(password), "Usuario de Prueba",
                AccountStatus.ACTIVE, true));
        log.info("Usuario de desarrollo creado: {}", email);
    }
}
