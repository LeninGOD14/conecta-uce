package com.conectauce.shared.domain.event;

import java.util.UUID;

/** Evento de dominio publicado por Moderación para que el contexto dueño oculte o elimine un contenido. */
public record ContentModerationRequestedEvent(
        UUID contentId,
        String contentType,
        String action,
        UUID moderatorId,
        String reason) {
}
