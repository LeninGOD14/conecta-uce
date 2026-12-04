package com.conectauce.foro.infrastructure.persistence;

import com.conectauce.foro.domain.model.ForumQuestion;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataForumQuestionRepository extends JpaRepository<ForumQuestion, UUID> {

    Page<ForumQuestion> findByCategoryId(UUID categoryId, Pageable pageable);
}
