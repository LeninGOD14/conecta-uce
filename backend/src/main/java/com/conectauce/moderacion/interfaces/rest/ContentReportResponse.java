package com.conectauce.moderacion.interfaces.rest;

import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ReportStatus;
import java.time.Instant;
import java.util.UUID;

public record ContentReportResponse(
        UUID id,
        UUID reporterId,
        UUID contentId,
        ContentType contentType,
        UUID targetAuthorId,
        String reason,
        ReportStatus status,
        UUID reviewedById,
        Instant reviewedAt,
        Instant createdAt) {

    public static ContentReportResponse from(ContentReport report) {
        return new ContentReportResponse(
                report.getId(),
                report.getReporterId(),
                report.getContentId(),
                report.getContentType(),
                report.getTargetAuthorId(),
                report.getReason(),
                report.getStatus(),
                report.getReviewedById(),
                report.getReviewedAt(),
                report.getCreatedAt());
    }
}
