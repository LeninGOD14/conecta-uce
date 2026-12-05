package com.conectauce.moderacion.domain.model;

import com.conectauce.moderacion.domain.ModerationErrors;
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

/** Agregado ReporteContenido (BC-05). Solo referencia otros contextos por UUID. */
@Entity
@Table(name = "content_report")
public class ContentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reporter_id", nullable = false)
    private UUID reporterId;

    @Column(name = "content_id", nullable = false)
    private UUID contentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    private ContentType contentType;

    @Column(name = "target_author_id")
    private UUID targetAuthorId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportStatus status = ReportStatus.PENDING;

    @Column(name = "reviewed_by_id")
    private UUID reviewedById;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ContentReport() {
        // Requerido por JPA.
    }

    public ContentReport(UUID reporterId, UUID contentId, ContentType contentType,
            UUID targetAuthorId, String reason, Instant createdAt) {
        this.reporterId = reporterId;
        this.contentId = contentId;
        this.contentType = contentType;
        this.targetAuthorId = targetAuthorId;
        this.reason = reason.trim();
        this.status = ReportStatus.PENDING;
        this.createdAt = createdAt;
    }

    public void dismiss(UUID moderatorId, Instant now) {
        ensurePending();
        this.status = ReportStatus.DISMISSED;
        this.reviewedById = moderatorId;
        this.reviewedAt = now;
    }

    public void resolve(UUID moderatorId, Instant now) {
        ensurePending();
        this.status = ReportStatus.RESOLVED;
        this.reviewedById = moderatorId;
        this.reviewedAt = now;
    }

    private void ensurePending() {
        if (this.status != ReportStatus.PENDING) {
            throw ModerationErrors.reportAlreadyReviewed();
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getReporterId() {
        return reporterId;
    }

    public UUID getContentId() {
        return contentId;
    }

    public ContentType getContentType() {
        return contentType;
    }

    public UUID getTargetAuthorId() {
        return targetAuthorId;
    }

    public String getReason() {
        return reason;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public UUID getReviewedById() {
        return reviewedById;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
