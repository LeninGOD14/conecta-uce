package com.conectauce.foro.infrastructure.persistence;

import com.conectauce.foro.domain.model.ForumCategory;
import com.conectauce.foro.domain.repository.ForumCategoryRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adaptador JPA del puerto {@link ForumCategoryRepository}. */
@Repository
class JpaForumCategoryRepository implements ForumCategoryRepository {

    private final SpringDataForumCategoryRepository jpa;

    JpaForumCategoryRepository(SpringDataForumCategoryRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<ForumCategory> findAllActive() {
        return jpa.findByActiveTrue();
    }

    @Override
    public Optional<ForumCategory> findById(UUID id) {
        return jpa.findById(id);
    }
}
