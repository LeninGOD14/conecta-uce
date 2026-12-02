package com.conectauce.identidad.infrastructure.persistence;

import com.conectauce.identidad.domain.model.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataAppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByInstitutionalEmailIgnoreCase(String institutionalEmail);
}
