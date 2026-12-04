package com.conectauce.foro.infrastructure.persistence;

import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.model.ForumQuestionFilter;
import com.conectauce.foro.domain.repository.ForumQuestionRepository;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.domain.PageRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adaptador JPA del puerto {@link ForumQuestionRepository}. */
@Repository
class JpaForumQuestionRepository implements ForumQuestionRepository {

    private final SpringDataForumQuestionRepository jpa;

    @PersistenceContext
    private EntityManager entityManager;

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

    /**
     * Combina filtros con un {@code WHERE} dinámico sobre SQL nativo: el texto necesita el
     * operador {@code @@} de búsqueda de texto completo de PostgreSQL, que JPQL no expresa.
     */
    @Override
    public Page<ForumQuestion> search(ForumQuestionFilter filter, PageRequest pageRequest) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        Map<String, Object> params = new HashMap<>();

        if (filter.categoryId() != null) {
            where.append(" AND category_id = :categoryId");
            params.put("categoryId", filter.categoryId());
        }
        if (filter.status() != null) {
            where.append(" AND status = :status");
            params.put("status", filter.status().name());
        }
        if (filter.createdFrom() != null) {
            where.append(" AND created_at >= :createdFrom");
            params.put("createdFrom", filter.createdFrom());
        }
        if (filter.createdTo() != null) {
            where.append(" AND created_at <= :createdTo");
            params.put("createdTo", filter.createdTo());
        }
        if (filter.text() != null && !filter.text().isBlank()) {
            where.append(" AND search_vector @@ websearch_to_tsquery('spanish', :text)");
            params.put("text", filter.text());
        }

        String direction = pageRequest.sortDirection() == PageRequest.SortDirection.ASC ? "ASC" : "DESC";
        String sql = "SELECT * FROM forum_question" + where + " ORDER BY created_at " + direction
                + " LIMIT :limit OFFSET :offset";
        String countSql = "SELECT count(*) FROM forum_question" + where;

        Query dataQuery = entityManager.createNativeQuery(sql, ForumQuestion.class);
        Query countQuery = entityManager.createNativeQuery(countSql);
        params.forEach((name, value) -> {
            dataQuery.setParameter(name, value);
            countQuery.setParameter(name, value);
        });
        dataQuery.setParameter("limit", pageRequest.size());
        dataQuery.setParameter("offset", pageRequest.page() * pageRequest.size());

        @SuppressWarnings("unchecked")
        List<ForumQuestion> items = dataQuery.getResultList();
        long totalItems = ((Number) countQuery.getSingleResult()).longValue();
        return Page.of(items, pageRequest, totalItems);
    }
}
