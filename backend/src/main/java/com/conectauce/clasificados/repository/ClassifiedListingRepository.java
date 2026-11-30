package com.conectauce.clasificados.repository;

import com.conectauce.clasificados.model.ClassifiedListing;
import com.conectauce.clasificados.model.ClassifiedStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassifiedListingRepository extends JpaRepository<ClassifiedListing, UUID> {

    @EntityGraph(attributePaths = {"seller", "images"})
    Optional<ClassifiedListing> findWithDetailsByIdAndStatusNot(UUID id, ClassifiedStatus excludedStatus);

    @EntityGraph(attributePaths = {"seller", "images"})
    List<ClassifiedListing> findAllBySellerIdAndStatusNotOrderByCreatedAtDesc(
            UUID sellerId,
            ClassifiedStatus excludedStatus);
}
