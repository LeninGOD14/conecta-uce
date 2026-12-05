package com.conectauce.moderacion.infrastructure.persistence;

import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ReportStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataContentReportRepository extends JpaRepository<ContentReport, UUID> {

    boolean existsByReporterIdAndContentIdAndContentType(
            UUID reporterId, UUID contentId, ContentType contentType);

    List<ContentReport> findByStatusOrderByCreatedAtAsc(ReportStatus status, Pageable pageable);
}
