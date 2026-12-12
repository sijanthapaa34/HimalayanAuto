package com.HimalayanAuto.CFMoto.repository.content;

import com.HimalayanAuto.CFMoto.model.content.WebsiteSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

/**
 * SINGLE-ROW repository for the global website settings.
 * The service layer guarantees exactly one row exists (lazily created).
 */
public interface WebsiteSettingRepository extends JpaRepository<WebsiteSetting, UUID> {

    @Query("SELECT s FROM WebsiteSetting s WHERE s.deletedAt IS NULL")
    List<WebsiteSetting> findAllByDeletedAtIsNull();
}
