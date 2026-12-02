package com.conectauce.identidad.infrastructure.seed;

import com.conectauce.identidad.application.port.PasswordHasher;
import com.conectauce.identidad.domain.model.AccountStatus;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.InstitutionalEmail;
import com.conectauce.identidad.domain.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Crea un usuario de prueba verificado. Solo existe con el perfil "dev". */
@Component
@Profile("dev")
public class DevUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevUserSeeder.class);

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final String email;
    private final String password;

    public DevUserSeeder(UserRepository users, PasswordHasher passwordHasher,
            @Value("${app.dev-user.email}") String email,
            @Value("${app.dev-user.password}") String password) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.email = InstitutionalEmail.normalize(email);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!InstitutionalEmail.isValid(email)) {
            throw new IllegalStateException("El usuario de desarrollo debe usar un correo @uce.edu.ec");
        }
        if (users.findByEmail(email).isPresent()) {
            return;
        }
        users.save(new AppUser(email, passwordHasher.hash(password), "Usuario de Prueba",
                AccountStatus.ACTIVE, true));
        log.info("Usuario de desarrollo creado: {}", email);
    }
}
