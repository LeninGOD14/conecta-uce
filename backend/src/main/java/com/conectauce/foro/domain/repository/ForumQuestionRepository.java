package com.conectauce.foro.domain.repository;

import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.domain.PageRequest;
import java.util.Optional;
import java.util.UUID;

/** Puerto del agregado Pregunta. La implementación vive en infrastructure/persistence. */
public interface ForumQuestionRepository {

    Optional<ForumQuestion> findById(UUID id);

    ForumQuestion save(ForumQuestion question);

    void deleteById(UUID id);

    /** @param categoryId {@code null} para listar de todas las categorías. */
    Page<ForumQuestion> search(UUID categoryId, PageRequest pageRequest);
}
