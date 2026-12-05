package com.conectauce.moderacion.interfaces.rest;

import com.conectauce.moderacion.application.ModerationService;
import com.conectauce.shared.infrastructure.security.AuthenticatedUserProvider;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Controlador REST de Moderación (BC-05: HU08, HU09, RN-04). */
@RestController
@RequestMapping("/api/v1/moderacion")
public class ModerationController {

    private final ModerationService moderationService;
    private final AuthenticatedUserProvider currentUser;

    public ModerationController(ModerationService moderationService, AuthenticatedUserProvider currentUser) {
        this.moderationService = moderationService;
        this.currentUser = currentUser;
    }

    @PostMapping("/reportes")
    @ResponseStatus(HttpStatus.CREATED)
    public ContentReportResponse reportContent(@Valid @RequestBody CreateReportRequest request) {
        return ContentReportResponse.from(moderationService.reportContent(
                currentUser.currentUserId(),
                request.contentId(),
                request.contentType(),
                request.targetAuthorId(),
                request.reason()));
    }

    @GetMapping("/reportes")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public List<ContentReportResponse> listPendingReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return moderationService.listPendingReports(page, size).stream()
                .map(ContentReportResponse::from)
                .toList();
    }

    @PostMapping("/reportes/{reportId}/acciones")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public ModerationActionResultResponse applyAction(
            @PathVariable UUID reportId,
            @Valid @RequestBody ModerationActionRequest request) {
        return ModerationActionResultResponse.from(moderationService.applyAction(
                currentUser.currentUserId(),
                reportId,
                request.action(),
                request.targetUserId(),
                request.reason()));
    }

    @GetMapping("/auditoria")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public List<ModerationAuditLogResponse> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return moderationService.listAuditLogs(page, size).stream()
                .map(ModerationAuditLogResponse::from)
                .toList();
    }
}
