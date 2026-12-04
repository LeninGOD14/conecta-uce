package com.conectauce.foro.interfaces.rest;

import com.conectauce.foro.domain.model.ForumCategory;
import java.util.UUID;

public record ForumCategoryResponse(UUID id, String name, String description) {

    public static ForumCategoryResponse from(ForumCategory category) {
        return new ForumCategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
