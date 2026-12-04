package com.conectauce.foro.application;

import com.conectauce.foro.domain.ForoErrors;
import com.conectauce.foro.domain.model.ForumCategory;
import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.model.ForumQuestionFilter;
import com.conectauce.foro.domain.repository.ForumCategoryRepository;
import com.conectauce.foro.domain.repository.ForumQuestionRepository;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.domain.PageRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de categorías y preguntas del foro. */
@Service
@Transactional
public class ForumService {

    private final ForumCategoryRepository categories;
    private final ForumQuestionRepository questions;

    public ForumService(ForumCategoryRepository categories, ForumQuestionRepository questions) {
        this.categories = categories;
        this.questions = questions;
    }

    @Transactional(readOnly = true)
    public List<ForumCategory> listCategories() {
        return categories.findAllActive();
    }

    public ForumQuestion createQuestion(UUID authorId, UUID categoryId, String title, String content) {
        assertCategoryExists(categoryId);
        return questions.save(ForumQuestion.publicar(authorId, categoryId, title, content));
    }

    public ForumQuestion updateQuestion(UUID questionId, UUID authorId, UUID categoryId, String title,
            String content) {
        assertCategoryExists(categoryId);
        ForumQuestion question = findQuestionOrThrow(questionId);
        question.assertOwnedBy(authorId);
        question.editar(categoryId, title, content);
        return questions.save(question);
    }

    public void deleteQuestion(UUID questionId, UUID authorId) {
        ForumQuestion question = findQuestionOrThrow(questionId);
        question.assertOwnedBy(authorId);
        questions.deleteById(questionId);
    }

    @Transactional(readOnly = true)
    public ForumQuestion getQuestion(UUID questionId) {
        return findQuestionOrThrow(questionId);
    }

    @Transactional(readOnly = true)
    public Page<ForumQuestion> listQuestions(ForumQuestionFilter filter, PageRequest pageRequest) {
        return questions.search(filter, pageRequest);
    }

    private ForumQuestion findQuestionOrThrow(UUID questionId) {
        return questions.findById(questionId).orElseThrow(ForoErrors::questionNotFound);
    }

    private void assertCategoryExists(UUID categoryId) {
        if (categoryId == null) {
            throw ForoErrors.categoryRequired();
        }
        if (categories.findById(categoryId).isEmpty()) {
            throw ForoErrors.categoryNotFound();
        }
    }
}
