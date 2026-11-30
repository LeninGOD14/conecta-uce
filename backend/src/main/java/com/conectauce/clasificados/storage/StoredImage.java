package com.conectauce.clasificados.storage;

public record StoredImage(
        String storageKey,
        String originalFilename,
        String contentType,
        long sizeBytes) {
}
