package com.conectauce.identidad.application;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    private static final String EMAIL = "a@uce.edu.ec";

    @Test
    void shouldBlockAfterMaxFailuresAndReleaseAfterWindow() {
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        Clock clock = mock(Clock.class);
        when(clock.instant()).thenReturn(start);
        LoginAttemptService service = new LoginAttemptService(clock);

        for (int i = 1; i < LoginAttemptService.MAX_FAILURES; i++) {
            service.recordFailure(EMAIL);
        }
        assertFalse(service.isBlocked(EMAIL));
        service.recordFailure(EMAIL);
        assertTrue(service.isBlocked(EMAIL));

        when(clock.instant()).thenReturn(start.plus(LoginAttemptService.WINDOW));
        assertFalse(service.isBlocked(EMAIL));
    }
}
