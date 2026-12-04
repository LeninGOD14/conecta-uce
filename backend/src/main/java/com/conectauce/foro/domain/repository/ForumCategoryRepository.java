package com.conectauce.foro.domain.repository;

import com.conectauce.foro.domain.model.ForumCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Puerto del agregado Categoría. La implementación vive en infrastructure/persistence. */
public interface ForumCategoryRepository {

    List<ForumCategory> findAllActive();

    Optional<ForumCategory> findById(UUID id);
}
