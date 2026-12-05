package com.conectauce.moderacion.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ModerationAction;
import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import com.conectauce.moderacion.domain.model.ReportStatus;
import com.conectauce.moderacion.domain.repository.ContentReportRepository;
import com.conectauce.moderacion.domain.repository.ModerationAuditLogRepository;
import com.conectauce.shared.domain.DomainException;
import com.conectauce.shared.domain.event.ContentModerationRequestedEvent;
import com.conectauce.shared.domain.event.UserSuspensionRequestedEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class ModerationServiceTest {

    private final ContentReportRepository reportRepository = mock(ContentReportRepository.class);
    private final ModerationAuditLogRepository auditLogRepository = mock(ModerationAuditLogRepository.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final Instant now = Instant.parse("2026-12-05T15:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    private final ModerationService service =
            new ModerationService(reportRepository, auditLogRepository, eventPublisher, clock);

    @Test
    void shouldCreateReportWhenNotDuplicated() {
        UUID reporterId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();

        when(reportRepository.existsByReporterIdAndContentIdAndContentType(
                reporterId, contentId, ContentType.PUBLICACION)).thenReturn(false);
        when(reportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ContentReport report = service.reportContent(
                reporterId, contentId, ContentType.PUBLICACION, authorId, "Contenido spam");

        assertEquals(reporterId, report.getReporterId());
        assertEquals(contentId, report.getContentId());
        assertEquals(ContentType.PUBLICACION, report.getContentType());
        assertEquals(ReportStatus.PENDING, report.getStatus());
        assertEquals(now, report.getCreatedAt());
    }

    @Test
    void shouldRejectDuplicateReportFromSameUser() {
        UUID reporterId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();

        when(reportRepository.existsByReporterIdAndContentIdAndContentType(
                reporterId, contentId, ContentType.PREGUNTA)).thenReturn(true);

        DomainException ex = assertThrows(DomainException.class, () ->
                service.reportContent(reporterId, contentId, ContentType.PREGUNTA, null, "Duplicado"));

        assertEquals(DomainException.Type.CONFLICT, ex.getType());
        assertEquals("DUPLICATE_REPORT", ex.getCode());
    }

    @Test
    void shouldResolveReportPublishEventAndWriteAuditOnHideContent() {
        UUID moderatorId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        ContentReport report = new ContentReport(
                UUID.randomUUID(), contentId, ContentType.ARTICULO, authorId, "Pago externo", now);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ModerationOutcome outcome = service.applyAction(
                moderatorId, reportId, ModerationAction.HIDE_CONTENT, null, "Incumple RN-02");

        assertEquals(ReportStatus.RESOLVED, outcome.report().getStatus());
        assertEquals(moderatorId, outcome.report().getReviewedById());
        assertNotNull(outcome.auditLog());
        assertEquals(ModerationAction.HIDE_CONTENT, outcome.auditLog().getAction());

        ArgumentCaptor<ContentModerationRequestedEvent> eventCaptor =
                ArgumentCaptor.forClass(ContentModerationRequestedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals(contentId, eventCaptor.getValue().contentId());
        assertEquals("HIDE_CONTENT", eventCaptor.getValue().action());
    }

    @Test
    void shouldPublishSuspensionEventAndAuditWhenSuspendingUser() {
        UUID moderatorId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        ContentReport report = new ContentReport(
                UUID.randomUUID(), UUID.randomUUID(), ContentType.PUBLICACION, authorId, "Acoso", now);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ModerationOutcome outcome = service.applyAction(
                moderatorId, reportId, ModerationAction.SUSPEND_USER, null, "Reincidencia");

        assertEquals(ReportStatus.RESOLVED, outcome.report().getStatus());
        ModerationAuditLog log = outcome.auditLog();
        assertEquals(authorId, log.getTargetUserId());

        ArgumentCaptor<UserSuspensionRequestedEvent> captor =
                ArgumentCaptor.forClass(UserSuspensionRequestedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(authorId, captor.getValue().userId());
    }
}
