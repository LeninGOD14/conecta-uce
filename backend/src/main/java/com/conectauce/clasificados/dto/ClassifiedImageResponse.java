package com.conectauce.clasificados.dto;

import java.util.UUID;

public record ClassifiedImageResponse(
        UUID id,
        String url,
        String contentType,
        long sizeBytes,
        int displayOrder) {
}
