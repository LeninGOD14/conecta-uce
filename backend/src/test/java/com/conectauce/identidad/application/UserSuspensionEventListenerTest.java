package com.conectauce.identidad.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.conectauce.identidad.domain.model.AccountStatus;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.repository.RefreshTokenRepository;
import com.conectauce.identidad.domain.repository.UserRepository;
import com.conectauce.shared.domain.DomainException;
import com.conectauce.shared.domain.event.UserSuspensionRequestedEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserSuspensionEventListenerTest {

    @Test
    void shouldSuspendUserAndRevokeRefreshTokensSoLoginIsBlocked() {
        UserRepository userRepository = mock(UserRepository.class);
        RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
        Instant now = Instant.parse("2026-12-05T15:00:00Z");
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);

        AppUser user = new AppUser("usuario@uce.edu.ec", "hash", "Usuario UCE", AccountStatus.ACTIVE, true);
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserSuspensionEventListener listener =
                new UserSuspensionEventListener(userRepository, refreshTokenRepository, clock);

        listener.onUserSuspensionRequested(new UserSuspensionRequestedEvent(userId, UUID.randomUUID(), "Spam"));

        assertEquals(AccountStatus.SUSPENDED, user.getAccountStatus());
        verify(userRepository).save(user);
        verify(refreshTokenRepository).revokeAllByUserId(user.getId(), now);

        DomainException signInError = assertThrows(DomainException.class, user::assertCanSignIn);
        assertEquals("ACCOUNT_SUSPENDED", signInError.getCode());
    }
}
