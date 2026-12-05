package com.conectauce.identidad.application;

import com.conectauce.identidad.domain.IdentityErrors;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.repository.RefreshTokenRepository;
import com.conectauce.identidad.domain.repository.UserRepository;
import com.conectauce.shared.domain.event.UserSuspensionRequestedEvent;
import java.time.Clock;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Escucha solicitudes de suspensión emitidas por Moderación sin acoplar ambos contextos. */
@Component
public class UserSuspensionEventListener {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    public UserSuspensionEventListener(UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository, Clock clock) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void onUserSuspensionRequested(UserSuspensionRequestedEvent event) {
        AppUser user = userRepository.findById(event.userId())
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(IdentityErrors::userNotFound);
        user.suspend();
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId(), clock.instant());
    }
}
