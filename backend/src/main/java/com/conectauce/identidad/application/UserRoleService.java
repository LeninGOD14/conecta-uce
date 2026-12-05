package com.conectauce.identidad.application;

import com.conectauce.identidad.domain.IdentityErrors;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.UserRole;
import com.conectauce.identidad.domain.repository.UserRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso de administración para actualizar el rol institucional de un usuario. */
@Service
public class UserRoleService {

    private final UserRepository userRepository;

    public UserRoleService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public AppUser changeRole(UUID userId, UserRole newRole) {
        AppUser user = userRepository.findById(userId)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(IdentityErrors::userNotFound);
        user.changeRole(newRole);
        return userRepository.save(user);
    }
}
