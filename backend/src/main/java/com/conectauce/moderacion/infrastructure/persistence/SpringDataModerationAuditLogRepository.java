package com.conectauce.moderacion.infrastructure.persistence;

import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataModerationAuditLogRepository extends JpaRepository<ModerationAuditLog, UUID> {

    List<ModerationAuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
