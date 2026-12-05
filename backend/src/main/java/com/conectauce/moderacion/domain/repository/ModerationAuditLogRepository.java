package com.conectauce.moderacion.domain.repository;

import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import java.util.List;

public interface ModerationAuditLogRepository {

    ModerationAuditLog save(ModerationAuditLog log);

    List<ModerationAuditLog> findRecent(int page, int size);
}
