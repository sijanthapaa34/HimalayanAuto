package com.HimalayanAuto.CFMoto.repository.content;

import com.HimalayanAuto.CFMoto.model.content.WebsiteBanner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebsiteBannerRepository extends JpaRepository<WebsiteBanner, UUID> {

    /** Active, non-deleted banners in carousel order (public hero slideshow). */
    @Query("SELECT b FROM WebsiteBanner b WHERE b.deletedAt IS NULL AND b.isActive = TRUE " +
           "ORDER BY b.sortOrder ASC, b.createdAt ASC")
    List<WebsiteBanner> findActiveOrdered();

    /** All non-deleted banners (staff management, includes drafts). */
    @Query("SELECT b FROM WebsiteBanner b WHERE b.deletedAt IS NULL " +
           "ORDER BY b.sortOrder ASC, b.createdAt ASC")
    List<WebsiteBanner> findAllOrdered();

    Optional<WebsiteBanner> findByIdAndDeletedAtIsNull(UUID id);
}
