package com.conectauce.moderacion.application;

import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ModerationAuditLog;

public record ModerationOutcome(ContentReport report, ModerationAuditLog auditLog) {
}
