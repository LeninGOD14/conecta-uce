package com.conectauce.foro.interfaces.rest;

import com.conectauce.foro.application.ForumService;
import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.model.ForumQuestionFilter;
import com.conectauce.foro.domain.model.QuestionStatus;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.domain.PageRequest;
import com.conectauce.shared.interfaces.rest.PageResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/foro")
public class ForumController {

    private static final Set<String> SORTABLE_FIELDS = Set.of("createdAt");

    private final ForumService forumService;

    public ForumController(ForumService forumService) {
        this.forumService = forumService;
    }

    @GetMapping("/categorias")
    public List<ForumCategoryResponse> listCategories() {
        return forumService.listCategories().stream().map(ForumCategoryResponse::from).toList();
    }

    @GetMapping("/preguntas")
    public PageResponse<ForumQuestionResponse> listQuestions(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) QuestionStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        PageRequest pageRequest = PageRequest.of(page, size, sort, SORTABLE_FIELDS);
        ForumQuestionFilter filter = new ForumQuestionFilter(categoryId, status, q, from, to);
        Page<ForumQuestion> questions = forumService.listQuestions(filter, pageRequest);
        return PageResponse.from(questions, ForumQuestionResponse::from);
    }

    @GetMapping("/preguntas/{id}")
    public ForumQuestionResponse getQuestion(@PathVariable UUID id) {
        return ForumQuestionResponse.from(forumService.getQuestion(id));
    }

    @PostMapping("/preguntas")
    @ResponseStatus(HttpStatus.CREATED)
    public ForumQuestionResponse createQuestion(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ForumQuestionRequest request) {
        ForumQuestion question = forumService.createQuestion(authorId(jwt), request.categoryId(),
                request.title(), request.content());
        return ForumQuestionResponse.from(question);
    }

    @PutMapping("/preguntas/{id}")
    public ForumQuestionResponse updateQuestion(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ForumQuestionRequest request) {
        ForumQuestion question = forumService.updateQuestion(id, authorId(jwt), request.categoryId(),
                request.title(), request.content());
        return ForumQuestionResponse.from(question);
    }

    @DeleteMapping("/preguntas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        forumService.deleteQuestion(id, authorId(jwt));
    }

    private UUID authorId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
