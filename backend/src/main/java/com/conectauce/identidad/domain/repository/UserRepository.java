package com.conectauce.identidad.domain.repository;

import com.conectauce.identidad.domain.model.AppUser;
import java.util.Optional;
import java.util.UUID;

/** Puerto del agregado Usuario. La implementación vive en infrastructure/persistence. */
public interface UserRepository {

    Optional<AppUser> findById(UUID id);

    Optional<AppUser> findByEmail(String institutionalEmail);

    AppUser save(AppUser user);
}
