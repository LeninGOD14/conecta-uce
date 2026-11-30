package com.conectauce.clasificados.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.conectauce.clasificados.dto.ClassifiedImageResponse;
import com.conectauce.clasificados.dto.ClassifiedResponse;
import com.conectauce.clasificados.dto.CreateClassifiedRequest;
import com.conectauce.clasificados.dto.UpdateClassifiedRequest;
import com.conectauce.clasificados.model.ClassifiedCategory;
import com.conectauce.clasificados.model.ClassifiedImage;
import com.conectauce.clasificados.model.ClassifiedListing;
import com.conectauce.clasificados.model.ClassifiedStatus;
import com.conectauce.clasificados.repository.ClassifiedImageRepository;
import com.conectauce.clasificados.repository.ClassifiedListingRepository;
import com.conectauce.clasificados.storage.ClassifiedImageStorage;
import com.conectauce.clasificados.storage.StoredImage;
import com.conectauce.common.error.BadRequestException;
import com.conectauce.common.error.ForbiddenOperationException;
import com.conectauce.common.error.ResourceNotFoundException;
import com.conectauce.common.security.CurrentUserProvider;
import com.conectauce.usuario.model.AppUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class ClassifiedServiceTest {

    @Mock
    private ClassifiedListingRepository listingRepository;

    @Mock
    private ClassifiedImageRepository imageRepository;

    @Mock
    private ClassifiedImageStorage imageStorage;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ClassifiedService classifiedService;

    private AppUser seller;
    private AppUser otherUser;

    @BeforeEach
    void setUp() {
        classifiedService = new ClassifiedService(
                listingRepository,
                imageRepository,
                imageStorage,
                currentUserProvider);

        seller = new AppUser(UUID.randomUUID(), "ney@uce.edu.ec", "hash", "Ney Flores");
        seller.setFaculty("FICA");
        seller.setCareer("Ingeniería de Software");

        otherUser = new AppUser(UUID.randomUUID(), "otro@uce.edu.ec", "hash", "Otro Estudiante");
    }

    @Test
    void createShouldAssociateCurrentUserAndTrimFields() {
        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.save(any(ClassifiedListing.class))).thenAnswer(invocation -> {
            ClassifiedListing saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        CreateClassifiedRequest request = new CreateClassifiedRequest(
                "  Calculadora científica Casio  ",
                "  En excelente estado, poco uso durante dos semestres.  ",
                ClassifiedCategory.SUPPLIES,
                new BigDecimal("18.50"));

        ClassifiedResponse response = classifiedService.create(request);

        assertNotNull(response.id());
        assertEquals("Calculadora científica Casio", response.title());
        assertEquals("En excelente estado, poco uso durante dos semestres.", response.description());
        assertEquals(ClassifiedCategory.SUPPLIES, response.category());
        assertEquals(new BigDecimal("18.50"), response.price());
        assertEquals(ClassifiedStatus.ACTIVE, response.status());
        assertEquals(seller.getId(), response.seller().id());
        assertEquals("Ney Flores", response.seller().fullName());
    }

    @Test
    void getByIdShouldThrowNotFoundWhenMissing() {
        UUID id = UUID.randomUUID();
        when(listingRepository.findWithDetailsByIdAndStatusNot(id, ClassifiedStatus.DELETED))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> classifiedService.getById(id));
    }

    @Test
    void listMineShouldReturnOnlyCurrentUserListings() {
        ClassifiedListing listing = sampleListing(seller);
        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.findAllBySellerIdAndStatusNotOrderByCreatedAtDesc(
                seller.getId(), ClassifiedStatus.DELETED))
                .thenReturn(List.of(listing));

        List<ClassifiedResponse> results = classifiedService.listMine();

        assertEquals(1, results.size());
        assertEquals(listing.getId(), results.getFirst().id());
    }

    @Test
    void updateShouldModifyListingWhenOwner() {
        ClassifiedListing listing = sampleListing(seller);
        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));
        when(listingRepository.save(any(ClassifiedListing.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateClassifiedRequest request = new UpdateClassifiedRequest(
                "Libro de Arquitectura de Software",
                "Segunda edición en español, sin subrayados ni daños.",
                ClassifiedCategory.BOOKS,
                new BigDecimal("25.00"),
                ClassifiedStatus.PAUSED);

        ClassifiedResponse updated = classifiedService.update(listing.getId(), request);

        assertEquals("Libro de Arquitectura de Software", updated.title());
        assertEquals(ClassifiedStatus.PAUSED, updated.status());
        assertEquals(new BigDecimal("25.00"), updated.price());
    }

    @Test
    void updateShouldRejectNonOwnerWithForbidden() {
        ClassifiedListing listing = sampleListing(seller);
        when(currentUserProvider.requireCurrentUser()).thenReturn(otherUser);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));

        UpdateClassifiedRequest request = new UpdateClassifiedRequest(
                "Título modificado",
                "Descripción suficientemente larga para pasar validación.",
                ClassifiedCategory.OTHER,
                new BigDecimal("10.00"),
                ClassifiedStatus.ACTIVE);

        assertThrows(ForbiddenOperationException.class, () -> classifiedService.update(listing.getId(), request));
    }

    @Test
    void updateShouldRejectDeletedStatusDirectly() {
        ClassifiedListing listing = sampleListing(seller);
        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));

        UpdateClassifiedRequest request = new UpdateClassifiedRequest(
                "Título válido",
                "Descripción suficientemente larga para pasar validación.",
                ClassifiedCategory.OTHER,
                new BigDecimal("10.00"),
                ClassifiedStatus.DELETED);

        assertThrows(BadRequestException.class, () -> classifiedService.update(listing.getId(), request));
    }

    @Test
    void deleteShouldSoftDeleteAndRemoveStoredImages() {
        ClassifiedListing listing = sampleListing(seller);
        ClassifiedImage img = new ClassifiedImage("abc.png", "foto.png", "image/png", 1024, 0);
        img.setId(UUID.randomUUID());
        listing.addImage(img);

        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));

        classifiedService.delete(listing.getId());

        assertEquals(ClassifiedStatus.DELETED, listing.getStatus());
        assertEquals(0, listing.getImages().size());
        verify(listingRepository).save(listing);
        verify(imageStorage).deleteQuietly("abc.png");
    }

    @Test
    void deleteShouldRejectNonOwnerWithForbidden() {
        ClassifiedListing listing = sampleListing(seller);
        when(currentUserProvider.requireCurrentUser()).thenReturn(otherUser);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));

        assertThrows(ForbiddenOperationException.class, () -> classifiedService.delete(listing.getId()));
    }

    @Test
    void uploadImageShouldPersistAndReturnUrl() {
        ClassifiedListing listing = sampleListing(seller);
        MockMultipartFile file = new MockMultipartFile("file", "libro.png", "image/png", new byte[] {1, 2, 3});

        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));
        when(imageStorage.store(file)).thenReturn(new StoredImage("uuid.png", "libro.png", "image/png", 3));
        when(imageRepository.save(any(ClassifiedImage.class))).thenAnswer(invocation -> {
            ClassifiedImage img = invocation.getArgument(0);
            img.setId(UUID.randomUUID());
            return img;
        });

        ClassifiedImageResponse response = classifiedService.uploadImage(listing.getId(), file);

        assertNotNull(response.id());
        assertEquals("/api/v1/clasificados/images/" + response.id(), response.url());
        assertEquals("image/png", response.contentType());
        assertEquals(0, response.displayOrder());
    }

    @Test
    void uploadImageShouldRejectWhenMaxImagesReached() {
        ClassifiedListing listing = sampleListing(seller);
        for (int i = 0; i < ClassifiedService.MAX_IMAGES_PER_LISTING; i++) {
            listing.addImage(new ClassifiedImage("k" + i + ".png", "f.png", "image/png", 10, i));
        }

        MockMultipartFile file = new MockMultipartFile("file", "extra.png", "image/png", new byte[] {1, 2});
        when(currentUserProvider.requireCurrentUser()).thenReturn(seller);
        when(listingRepository.findWithDetailsByIdAndStatusNot(listing.getId(), ClassifiedStatus.DELETED))
                .thenReturn(Optional.of(listing));

        assertThrows(BadRequestException.class, () -> classifiedService.uploadImage(listing.getId(), file));
    }

    private ClassifiedListing sampleListing(AppUser owner) {
        ClassifiedListing listing = new ClassifiedListing(
                owner,
                "Libro de Cálculo",
                "Libro usado en buen estado para primer semestre.",
                ClassifiedCategory.BOOKS,
                new BigDecimal("15.00"));
        listing.setId(UUID.randomUUID());
        return listing;
    }
}
