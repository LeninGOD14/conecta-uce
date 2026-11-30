package com.conectauce.clasificados.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.conectauce.clasificados.dto.ClassifiedImageResponse;
import com.conectauce.clasificados.dto.ClassifiedResponse;
import com.conectauce.clasificados.dto.SellerSummaryResponse;
import com.conectauce.clasificados.model.ClassifiedCategory;
import com.conectauce.clasificados.model.ClassifiedStatus;
import com.conectauce.clasificados.service.ClassifiedService;
import com.conectauce.common.error.ForbiddenOperationException;
import com.conectauce.common.error.GlobalExceptionHandler;
import com.conectauce.common.error.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ClassifiedControllerTest {

    @Mock
    private ClassifiedService classifiedService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClassifiedController(classifiedService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void postCreateShouldReturn201OnValidPayload() throws Exception {
        UUID id = UUID.randomUUID();
        when(classifiedService.create(any())).thenReturn(sampleResponse(id));

        mockMvc.perform(post("/api/v1/clasificados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Libro de Estructuras de Datos",
                                  "description": "Libro usado en excelente estado para tercer semestre.",
                                  "category": "BOOKS",
                                  "price": 12.50
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.title").value("Libro de Estructuras de Datos"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void postCreateShouldReturn400WithFieldErrorsWhenInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/clasificados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "A",
                                  "description": "corta",
                                  "category": null,
                                  "price": -5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
    }

    @Test
    void getByIdShouldReturn404WhenNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(classifiedService.getById(id)).thenThrow(new ResourceNotFoundException("No existe"));

        mockMvc.perform(get("/api/v1/clasificados/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void putUpdateShouldReturn403WhenForbidden() throws Exception {
        UUID id = UUID.randomUUID();
        when(classifiedService.update(eq(id), any()))
                .thenThrow(new ForbiddenOperationException("Solo el vendedor puede modificar"));

        mockMvc.perform(put("/api/v1/clasificados/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Título actualizado",
                                  "description": "Descripción suficientemente larga para validación.",
                                  "category": "BOOKS",
                                  "price": 15.00,
                                  "status": "ACTIVE"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void deleteShouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(classifiedService).delete(id);

        mockMvc.perform(delete("/api/v1/clasificados/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void uploadImageShouldReturn201() throws Exception {
        UUID listingId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile("file", "foto.jpg", "image/jpeg", new byte[] {1, 2, 3});

        when(classifiedService.uploadImage(eq(listingId), any()))
                .thenReturn(new ClassifiedImageResponse(
                        imageId,
                        "/api/v1/clasificados/images/" + imageId,
                        "image/jpeg",
                        3,
                        0));

        mockMvc.perform(multipart("/api/v1/clasificados/{id}/images", listingId).file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(imageId.toString()))
                .andExpect(jsonPath("$.url").value("/api/v1/clasificados/images/" + imageId));
    }

    private ClassifiedResponse sampleResponse(UUID id) {
        return new ClassifiedResponse(
                id,
                "Libro de Estructuras de Datos",
                "Libro usado en excelente estado para tercer semestre.",
                ClassifiedCategory.BOOKS,
                new BigDecimal("12.50"),
                ClassifiedStatus.ACTIVE,
                new SellerSummaryResponse(UUID.randomUUID(), "Ney Flores", "FICA", "Software", null),
                List.of(),
                Instant.now(),
                Instant.now());
    }
}
