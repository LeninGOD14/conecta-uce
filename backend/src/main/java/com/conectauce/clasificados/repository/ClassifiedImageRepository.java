package com.conectauce.clasificados.repository;

import com.conectauce.clasificados.model.ClassifiedImage;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassifiedImageRepository extends JpaRepository<ClassifiedImage, UUID> {

    Optional<ClassifiedImage> findByIdAndListingId(UUID id, UUID listingId);
}
