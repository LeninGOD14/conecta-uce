package com.conectauce.moderacion.interfaces.rest;

import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ModerationAction;
import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import java.time.Instant;
import java.util.UUID;

public record ModerationAuditLogResponse(
        UUID id,
        UUID reportId,
        UUID moderatorId,
        ModerationAction action,
        UUID contentId,
        ContentType contentType,
        UUID targetUserId,
        String reason,
        Instant createdAt) {

    public static ModerationAuditLogResponse from(ModerationAuditLog log) {
        return new ModerationAuditLogResponse(
                log.getId(),
                log.getReportId(),
                log.getModeratorId(),
                log.getAction(),
                log.getContentId(),
                log.getContentType(),
                log.getTargetUserId(),
                log.getReason(),
                log.getCreatedAt());
    }
}
