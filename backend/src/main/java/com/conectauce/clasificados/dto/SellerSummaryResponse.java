package com.conectauce.clasificados.dto;

import java.util.UUID;

public record SellerSummaryResponse(
        UUID id,
        String fullName,
        String faculty,
        String career,
        String avatarUrl) {
}
