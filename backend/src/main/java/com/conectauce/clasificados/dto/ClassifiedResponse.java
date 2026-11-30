package com.conectauce.clasificados.dto;

import com.conectauce.clasificados.model.ClassifiedCategory;
import com.conectauce.clasificados.model.ClassifiedStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ClassifiedResponse(
        UUID id,
        String title,
        String description,
        ClassifiedCategory category,
        BigDecimal price,
        ClassifiedStatus status,
        SellerSummaryResponse seller,
        List<ClassifiedImageResponse> images,
        Instant createdAt,
        Instant updatedAt) {
}
