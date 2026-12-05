package com.conectauce.moderacion.infrastructure.persistence;

import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ReportStatus;
import com.conectauce.moderacion.domain.repository.ContentReportRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class JpaContentReportRepository implements ContentReportRepository {

    private final SpringDataContentReportRepository delegate;

    JpaContentReportRepository(SpringDataContentReportRepository delegate) {
        this.delegate = delegate;
    }

    @Override
    public ContentReport save(ContentReport report) {
        return delegate.save(report);
    }

    @Override
    public Optional<ContentReport> findById(UUID id) {
        return delegate.findById(id);
    }

    @Override
    public boolean existsByReporterIdAndContentIdAndContentType(
            UUID reporterId, UUID contentId, ContentType contentType) {
        return delegate.existsByReporterIdAndContentIdAndContentType(reporterId, contentId, contentType);
    }

    @Override
    public List<ContentReport> findPending(int page, int size) {
        return delegate.findByStatusOrderByCreatedAtAsc(ReportStatus.PENDING, PageRequest.of(page, size));
    }
}
