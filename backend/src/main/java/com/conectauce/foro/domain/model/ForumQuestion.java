package com.conectauce.foro.domain.model;

import com.conectauce.foro.domain.ForoErrors;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Raíz del agregado Pregunta. RN-03: no puede existir sin categoría. */
@Entity
@Table(name = "forum_question")
public class ForumQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QuestionStatus status = QuestionStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected ForumQuestion() {
        // Requerido por JPA.
    }

    private ForumQuestion(UUID authorId, UUID categoryId, String title, String content) {
        this.authorId = authorId;
        this.categoryId = categoryId;
        this.title = title;
        this.content = content;
    }

    public static ForumQuestion publicar(UUID authorId, UUID categoryId, String title, String content) {
        if (categoryId == null) {
            throw ForoErrors.categoryRequired();
        }
        return new ForumQuestion(authorId, categoryId, title, content);
    }

    /** Solo el autor puede editar o eliminar su propia pregunta. */
    public void assertOwnedBy(UUID userId) {
        if (!authorId.equals(userId)) {
            throw ForoErrors.notQuestionAuthor();
        }
    }

    public void editar(UUID categoryId, String title, String content) {
        if (categoryId == null) {
            throw ForoErrors.categoryRequired();
        }
        this.categoryId = categoryId;
        this.title = title;
        this.content = content;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public QuestionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
