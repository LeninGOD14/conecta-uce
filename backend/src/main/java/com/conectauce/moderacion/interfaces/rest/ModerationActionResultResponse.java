package com.conectauce.moderacion.interfaces.rest;

import com.conectauce.moderacion.application.ModerationOutcome;

public record ModerationActionResultResponse(
        ContentReportResponse report,
        ModerationAuditLogResponse auditLog) {

    public static ModerationActionResultResponse from(ModerationOutcome outcome) {
        return new ModerationActionResultResponse(
                ContentReportResponse.from(outcome.report()),
                ModerationAuditLogResponse.from(outcome.auditLog()));
    }
}
