package com.conectauce.moderacion.infrastructure.persistence;

import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import com.conectauce.moderacion.domain.repository.ModerationAuditLogRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class JpaModerationAuditLogRepository implements ModerationAuditLogRepository {

    private final SpringDataModerationAuditLogRepository delegate;

    JpaModerationAuditLogRepository(SpringDataModerationAuditLogRepository delegate) {
        this.delegate = delegate;
    }

    @Override
    public ModerationAuditLog save(ModerationAuditLog log) {
        return delegate.save(log);
    }

    @Override
    public List<ModerationAuditLog> findRecent(int page, int size) {
        return delegate.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
    }
}
