package com.HimalayanAuto.CFMoto.repository.content;

import com.HimalayanAuto.CFMoto.model.content.CmsPage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsPageRepository extends JpaRepository<CmsPage, UUID> {
    Optional<CmsPage> findBySlugAndIsPublishedTrueAndDeletedAtIsNull(String slug);
    List<CmsPage> findByIsPublishedTrueAndDeletedAtIsNullOrderByDisplayOrder();
    List<CmsPage> findByDisplayInFooterTrueAndIsPublishedTrueAndDeletedAtIsNullOrderByDisplayOrder();
}
