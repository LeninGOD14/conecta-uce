package com.conectauce.foro.infrastructure.persistence;

import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.repository.ForumQuestionRepository;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.domain.PageRequest;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/** Adaptador JPA del puerto {@link ForumQuestionRepository}. */
@Repository
class JpaForumQuestionRepository implements ForumQuestionRepository {

    private static final String DEFAULT_SORT_FIELD = "createdAt";

    private final SpringDataForumQuestionRepository jpa;

    JpaForumQuestionRepository(SpringDataForumQuestionRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<ForumQuestion> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public ForumQuestion save(ForumQuestion question) {
        return jpa.save(question);
    }

    @Override
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    @Override
    public Page<ForumQuestion> search(UUID categoryId, PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest pageable = org.springframework.data.domain.PageRequest.of(
                pageRequest.page(), pageRequest.size(), toSort(pageRequest));

        org.springframework.data.domain.Page<ForumQuestion> result = categoryId == null
                ? jpa.findAll(pageable)
                : jpa.findByCategoryId(categoryId, pageable);

        return new Page<>(result.getContent(), pageRequest.page(), pageRequest.size(),
                result.getTotalElements(), result.getTotalPages());
    }

    /** Sin orden explícito, las preguntas más recientes van primero. */
    private Sort toSort(PageRequest pageRequest) {
        if (pageRequest.sortField() == null) {
            return Sort.by(DEFAULT_SORT_FIELD).descending();
        }
        Sort.Direction direction = pageRequest.sortDirection() == PageRequest.SortDirection.DESC
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(direction, pageRequest.sortField());
    }
}
