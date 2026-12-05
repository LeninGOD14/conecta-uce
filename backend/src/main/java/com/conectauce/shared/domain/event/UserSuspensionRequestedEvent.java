package com.conectauce.shared.domain.event;

import java.util.UUID;

/** Evento de dominio publicado por Moderación para suspender a un usuario en Identidad. */
public record UserSuspensionRequestedEvent(
        UUID userId,
        UUID moderatorId,
        String reason) {
}
