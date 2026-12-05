package com.conectauce.moderacion.domain.repository;

import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContentReportRepository {

    ContentReport save(ContentReport report);

    Optional<ContentReport> findById(UUID id);

    boolean existsByReporterIdAndContentIdAndContentType(
            UUID reporterId, UUID contentId, ContentType contentType);

    List<ContentReport> findPending(int page, int size);
}
