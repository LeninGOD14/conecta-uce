package com.conectauce.foro.infrastructure.persistence;

import com.conectauce.foro.domain.model.ForumCategory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataForumCategoryRepository extends JpaRepository<ForumCategory, UUID> {

    List<ForumCategory> findByActiveTrue();
}
