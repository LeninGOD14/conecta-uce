package com.conectauce.identidad.infrastructure.persistence;

import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adaptador JPA del puerto {@link UserRepository}. */
@Repository
class JpaUserRepository implements UserRepository {

    private final SpringDataAppUserRepository jpa;

    JpaUserRepository(SpringDataAppUserRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<AppUser> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<AppUser> findByEmail(String institutionalEmail) {
        return jpa.findByInstitutionalEmailIgnoreCase(institutionalEmail);
    }

    @Override
    public AppUser save(AppUser user) {
        return jpa.save(user);
    }
}
