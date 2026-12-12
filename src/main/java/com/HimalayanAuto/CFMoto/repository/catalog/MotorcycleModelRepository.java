package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MotorcycleModelRepository extends JpaRepository<MotorcycleModel, UUID> {

    Optional<MotorcycleModel> findBySlugAndDeletedAtIsNull(String slug);

    Optional<MotorcycleModel> findBySlug(@NotBlank @Size(max = 40) String slug);

    Optional<MotorcycleModel> findByIdAndDeletedAtIsNull(UUID modelId);

    boolean existsByBrand_IdAndSlugAndDeletedAtIsNull(UUID id, String slug);

    List<MotorcycleModel> findAllByDeletedAtIsNull();

    List<MotorcycleModel> findByBrand_SlugAndDeletedAtIsNull(String slug);

    // ─── Public catalogue queries ──────────────────────────────────────────

    /**
     * Published, active, non-deleted models for the public catalogue listing.
     * Ordered by model year descending so newest models appear first.
     */
    @Query("SELECT m FROM MotorcycleModel m " +
           "WHERE m.deletedAt IS NULL AND m.isPublished = TRUE AND m.isActive = TRUE " +
           "ORDER BY m.modelYear DESC, m.name ASC")
    List<MotorcycleModel> findPublishedActive();

    /**
     * Featured, published, active, non-deleted models for the homepage
     * featured motorcycles section.
     */
    @Query("SELECT m FROM MotorcycleModel m " +
           "WHERE m.deletedAt IS NULL AND m.isPublished = TRUE AND m.isActive = TRUE " +
           "AND m.isFeatured = TRUE " +
           "ORDER BY m.name ASC")
    List<MotorcycleModel> findFeaturedPublished();

    // ─── Staff management queries ─────────────────────────────────────────

    /**
     * All non-deleted models for staff management. Accepts optional filters
     * applied by the service layer (search, status, featured).
     */
    @Query("SELECT m FROM MotorcycleModel m " +
           "LEFT JOIN FETCH m.brand b " +
           "WHERE m.deletedAt IS NULL " +
           "ORDER BY m.isPublished DESC, m.name ASC")
    List<MotorcycleModel> findAllForStaff();
}
