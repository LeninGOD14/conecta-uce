package com.conectauce.clasificados.controller;

import com.conectauce.clasificados.dto.ClassifiedImageResponse;
import com.conectauce.clasificados.dto.ClassifiedResponse;
import com.conectauce.clasificados.dto.CreateClassifiedRequest;
import com.conectauce.clasificados.dto.UpdateClassifiedRequest;
import com.conectauce.clasificados.service.ClassifiedService;
import com.conectauce.clasificados.service.ClassifiedService.LoadedImage;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/clasificados")
public class ClassifiedController {

    private final ClassifiedService classifiedService;

    public ClassifiedController(ClassifiedService classifiedService) {
        this.classifiedService = classifiedService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClassifiedResponse create(@Valid @RequestBody CreateClassifiedRequest request) {
        return classifiedService.create(request);
    }

    @GetMapping("/mine")
    public List<ClassifiedResponse> listMine() {
        return classifiedService.listMine();
    }

    @GetMapping("/{id}")
    public ClassifiedResponse getById(@PathVariable UUID id) {
        return classifiedService.getById(id);
    }

    @PutMapping("/{id}")
    public ClassifiedResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateClassifiedRequest request) {
        return classifiedService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        classifiedService.delete(id);
    }

    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ClassifiedImageResponse uploadImage(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {
        return classifiedService.uploadImage(id, file);
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        classifiedService.deleteImage(id, imageId);
    }

    @GetMapping("/images/{imageId}")
    public ResponseEntity<Resource> getImage(@PathVariable UUID imageId) {
        LoadedImage loaded = classifiedService.loadImage(imageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(loaded.resource());
    }
}
