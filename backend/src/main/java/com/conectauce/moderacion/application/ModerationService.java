package com.conectauce.moderacion.application;

import com.conectauce.moderacion.domain.ModerationErrors;
import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ModerationAction;
import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import com.conectauce.moderacion.domain.repository.ContentReportRepository;
import com.conectauce.moderacion.domain.repository.ModerationAuditLogRepository;
import com.conectauce.shared.domain.event.ContentModerationRequestedEvent;
import com.conectauce.shared.domain.event.UserSuspensionRequestedEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de Moderación (BC-05: HU08, HU09, RN-04). */
@Service
public class ModerationService {

    private final ContentReportRepository reportRepository;
    private final ModerationAuditLogRepository auditLogRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ModerationService(ContentReportRepository reportRepository,
            ModerationAuditLogRepository auditLogRepository,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.reportRepository = reportRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public ContentReport reportContent(UUID reporterId, UUID contentId, ContentType contentType,
            UUID targetAuthorId, String reason) {
        if (reportRepository.existsByReporterIdAndContentIdAndContentType(reporterId, contentId, contentType)) {
            throw ModerationErrors.duplicateReport();
        }
        ContentReport report = new ContentReport(
                reporterId, contentId, contentType, targetAuthorId, reason, clock.instant());
        return reportRepository.save(report);
    }

    @Transactional(readOnly = true)
    public List<ContentReport> listPendingReports(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        return reportRepository.findPending(safePage, safeSize);
    }

    @Transactional
    public ModerationOutcome applyAction(UUID moderatorId, UUID reportId, ModerationAction action,
            UUID explicitTargetUserId, String reason) {
        ContentReport report = reportRepository.findById(reportId)
                .orElseThrow(ModerationErrors::reportNotFound);

        Instant now = clock.instant();
        UUID targetUserId = explicitTargetUserId != null ? explicitTargetUserId : report.getTargetAuthorId();

        switch (action) {
            case DISMISS_REPORT -> report.dismiss(moderatorId, now);
            case HIDE_CONTENT, DELETE_CONTENT -> {
                report.resolve(moderatorId, now);
                eventPublisher.publishEvent(new ContentModerationRequestedEvent(
                        report.getContentId(), report.getContentType().name(), action.name(), moderatorId, reason));
            }
            case SUSPEND_USER -> {
                if (targetUserId == null) {
                    throw ModerationErrors.targetUserRequired();
                }
                report.resolve(moderatorId, now);
                eventPublisher.publishEvent(new UserSuspensionRequestedEvent(targetUserId, moderatorId, reason));
            }
        }

        ContentReport savedReport = reportRepository.save(report);
        ModerationAuditLog audit = auditLogRepository.save(new ModerationAuditLog(
                savedReport.getId(),
                moderatorId,
                action,
                savedReport.getContentId(),
                savedReport.getContentType(),
                targetUserId,
                reason,
                now));
        return new ModerationOutcome(savedReport, audit);
    }

    @Transactional(readOnly = true)
    public List<ModerationAuditLog> listAuditLogs(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        return auditLogRepository.findRecent(safePage, safeSize);
    }
}
