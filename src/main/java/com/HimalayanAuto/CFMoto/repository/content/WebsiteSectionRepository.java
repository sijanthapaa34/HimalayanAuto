package com.HimalayanAuto.CFMoto.repository.content;

import com.HimalayanAuto.CFMoto.model.common.enums.WebsitePage;
import com.HimalayanAuto.CFMoto.model.content.WebsiteSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebsiteSectionRepository extends JpaRepository<WebsiteSection, UUID> {

    /** Published sections of one page in display order (public reads). */
    @Query("SELECT s FROM WebsiteSection s WHERE s.deletedAt IS NULL AND s.isPublished = TRUE " +
           "AND s.page = :page ORDER BY s.sortOrder ASC, s.createdAt ASC")
    List<WebsiteSection> findPublishedByPage(@Param("page") WebsitePage page);

    /** All sections of one page (staff management, includes drafts). */
    @Query("SELECT s FROM WebsiteSection s WHERE s.deletedAt IS NULL AND s.page = :page " +
           "ORDER BY s.sortOrder ASC, s.createdAt ASC")
    List<WebsiteSection> findAllByPage(@Param("page") WebsitePage page);

    Optional<WebsiteSection> findByIdAndDeletedAtIsNull(UUID id);

    /** All non-deleted sections (staff management, all pages). */
    @Query("SELECT s FROM WebsiteSection s WHERE s.deletedAt IS NULL " +
           "ORDER BY s.page ASC, s.sortOrder ASC, s.createdAt ASC")
    List<WebsiteSection> findAllByDeletedAtIsNull();
}
