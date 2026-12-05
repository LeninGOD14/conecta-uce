package com.conectauce.moderacion.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Registro de auditoría inmutable para cada acción de moderación (HU08, RN-04). */
@Entity
@Table(name = "moderation_audit_log")
public class ModerationAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "report_id", nullable = false)
    private UUID reportId;

    @Column(name = "moderator_id", nullable = false)
    private UUID moderatorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ModerationAction action;

    @Column(name = "content_id", nullable = false)
    private UUID contentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    private ContentType contentType;

    @Column(name = "target_user_id")
    private UUID targetUserId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ModerationAuditLog() {
        // Requerido por JPA.
    }

    public ModerationAuditLog(UUID reportId, UUID moderatorId, ModerationAction action,
            UUID contentId, ContentType contentType, UUID targetUserId, String reason, Instant createdAt) {
        this.reportId = reportId;
        this.moderatorId = moderatorId;
        this.action = action;
        this.contentId = contentId;
        this.contentType = contentType;
        this.targetUserId = targetUserId;
        this.reason = reason.trim();
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getReportId() {
        return reportId;
    }

    public UUID getModeratorId() {
        return moderatorId;
    }

    public ModerationAction getAction() {
        return action;
    }

    public UUID getContentId() {
        return contentId;
    }

    public ContentType getContentType() {
        return contentType;
    }

    public UUID getTargetUserId() {
        return targetUserId;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
