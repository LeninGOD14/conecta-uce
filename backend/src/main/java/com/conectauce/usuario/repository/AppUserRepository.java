package com.conectauce.usuario.repository;

import com.conectauce.usuario.model.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByInstitutionalEmailIgnoreCase(String institutionalEmail);
}
