package com.conectauce.clasificados.service;

import com.conectauce.clasificados.dto.ClassifiedImageResponse;
import com.conectauce.clasificados.dto.ClassifiedResponse;
import com.conectauce.clasificados.dto.CreateClassifiedRequest;
import com.conectauce.clasificados.dto.SellerSummaryResponse;
import com.conectauce.clasificados.dto.UpdateClassifiedRequest;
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
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ClassifiedService {

    public static final int MAX_IMAGES_PER_LISTING = 5;

    private final ClassifiedListingRepository listingRepository;
    private final ClassifiedImageRepository imageRepository;
    private final ClassifiedImageStorage imageStorage;
    private final CurrentUserProvider currentUserProvider;

    public ClassifiedService(
            ClassifiedListingRepository listingRepository,
            ClassifiedImageRepository imageRepository,
            ClassifiedImageStorage imageStorage,
            CurrentUserProvider currentUserProvider) {
        this.listingRepository = listingRepository;
        this.imageRepository = imageRepository;
        this.imageStorage = imageStorage;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public ClassifiedResponse create(CreateClassifiedRequest request) {
        AppUser seller = currentUserProvider.requireCurrentUser();
        ClassifiedListing listing = new ClassifiedListing(
                seller,
                request.title().trim(),
                request.description().trim(),
                request.category(),
                request.price());
        ClassifiedListing saved = listingRepository.save(listing);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ClassifiedResponse getById(UUID id) {
        ClassifiedListing listing = findActiveListingOrThrow(id);
        return toResponse(listing);
    }

    @Transactional(readOnly = true)
    public List<ClassifiedResponse> listMine() {
        AppUser currentUser = currentUserProvider.requireCurrentUser();
        return listingRepository
                .findAllBySellerIdAndStatusNotOrderByCreatedAtDesc(currentUser.getId(), ClassifiedStatus.DELETED)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ClassifiedResponse update(UUID id, UpdateClassifiedRequest request) {
        AppUser currentUser = currentUserProvider.requireCurrentUser();
        ClassifiedListing listing = findActiveListingOrThrow(id);
        assertOwnership(listing, currentUser);

        if (request.status() == ClassifiedStatus.DELETED) {
            throw new BadRequestException("Para eliminar una publicación utiliza el endpoint DELETE.");
        }

        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setCategory(request.category());
        listing.setPrice(request.price());
        if (request.status() != null) {
            listing.setStatus(request.status());
        }

        ClassifiedListing saved = listingRepository.save(listing);
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        AppUser currentUser = currentUserProvider.requireCurrentUser();
        ClassifiedListing listing = findActiveListingOrThrow(id);
        assertOwnership(listing, currentUser);

        List<String> keysToDelete = listing.getImages().stream()
                .map(ClassifiedImage::getStorageKey)
                .toList();
        listing.getImages().clear();
        listing.setStatus(ClassifiedStatus.DELETED);
        listingRepository.save(listing);

        keysToDelete.forEach(imageStorage::deleteQuietly);
    }

    @Transactional
    public ClassifiedImageResponse uploadImage(UUID listingId, MultipartFile file) {
        AppUser currentUser = currentUserProvider.requireCurrentUser();
        ClassifiedListing listing = findActiveListingOrThrow(listingId);
        assertOwnership(listing, currentUser);

        if (listing.getImages().size() >= MAX_IMAGES_PER_LISTING) {
            throw new BadRequestException(
                    "Una publicación puede tener como máximo " + MAX_IMAGES_PER_LISTING + " imágenes.");
        }

        StoredImage stored = imageStorage.store(file);
        int nextOrder = listing.getImages().stream()
                .mapToInt(ClassifiedImage::getDisplayOrder)
                .max()
                .orElse(-1) + 1;

        ClassifiedImage image = new ClassifiedImage(
                stored.storageKey(),
                stored.originalFilename(),
                stored.contentType(),
                stored.sizeBytes(),
                nextOrder);
        listing.addImage(image);

        ClassifiedImage saved = imageRepository.save(image);
        return toImageResponse(saved);
    }

    @Transactional
    public void deleteImage(UUID listingId, UUID imageId) {
        AppUser currentUser = currentUserProvider.requireCurrentUser();
        ClassifiedListing listing = findActiveListingOrThrow(listingId);
        assertOwnership(listing, currentUser);

        ClassifiedImage image = imageRepository.findByIdAndListingId(imageId, listingId)
                .orElseThrow(() -> new ResourceNotFoundException("La imagen no existe en esta publicación."));

        String storageKey = image.getStorageKey();
        listing.removeImage(image);
        imageRepository.delete(image);
        imageStorage.deleteQuietly(storageKey);
    }

    @Transactional(readOnly = true)
    public LoadedImage loadImage(UUID imageId) {
        ClassifiedImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("La imagen solicitada no existe."));
        Resource resource = imageStorage.loadAsResource(image.getStorageKey());
        return new LoadedImage(resource, image.getContentType());
    }

    private ClassifiedListing findActiveListingOrThrow(UUID id) {
        return listingRepository.findWithDetailsByIdAndStatusNot(id, ClassifiedStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("La publicación solicitada no existe."));
    }

    private void assertOwnership(ClassifiedListing listing, AppUser currentUser) {
        if (!listing.getSeller().getId().equals(currentUser.getId())) {
            throw new ForbiddenOperationException("Solo el vendedor puede modificar o eliminar esta publicación.");
        }
    }

    private ClassifiedResponse toResponse(ClassifiedListing listing) {
        AppUser seller = listing.getSeller();
        SellerSummaryResponse sellerSummary = new SellerSummaryResponse(
                seller.getId(),
                seller.getFullName(),
                seller.getFaculty(),
                seller.getCareer(),
                seller.getAvatarUrl());

        List<ClassifiedImageResponse> imageResponses = listing.getImages().stream()
                .map(this::toImageResponse)
                .toList();

        return new ClassifiedResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getCategory(),
                listing.getPrice(),
                listing.getStatus(),
                sellerSummary,
                imageResponses,
                listing.getCreatedAt(),
                listing.getUpdatedAt());
    }

    private ClassifiedImageResponse toImageResponse(ClassifiedImage image) {
        return new ClassifiedImageResponse(
                image.getId(),
                "/api/v1/clasificados/images/" + image.getId(),
                image.getContentType(),
                image.getSizeBytes(),
                image.getDisplayOrder());
    }

    public record LoadedImage(Resource resource, String contentType) {
    }
}
