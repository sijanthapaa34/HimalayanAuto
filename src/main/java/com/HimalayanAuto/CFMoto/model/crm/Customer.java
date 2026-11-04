package com.HimalayanAuto.CFMoto.model.crm;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.CustomerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Customer record. One per real-world person.
 *
 * Deduplication rule: phone number is unique among non-deleted customers.
 * A partial unique index in Postgres enforces this:
 *   CREATE UNIQUE INDEX uk_customers_phone_active
 *   ON customers (phone) WHERE deleted_at IS NULL;
 *
 * This allows soft-deleted customers' phones to be reused (rare but valid).
 *
 * Consent fields (consentSms, consentEmail) MUST be respected by all
 * notification services. Default = false; opt-in only.
 */
@Entity
@Table(
    name = "customers",
    indexes = {
        @Index(name = "idx_customers_phone", columnList = "phone"),
        @Index(name = "idx_customers_type", columnList = "type")
    }
)
@Getter
@Setter
public class Customer extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    /**
     * Nepal mobile format: +977 98XXXXXXXX.
     * Stored as E.164 for WhatsApp integration: +97798XXXXXXXX
     * Display formatted: +977 98-XXXX XXXX
     */
    @Column(nullable = false, length = 20)
    private String phone;

    @Column(length = 120)
    private String email;

    @Column(columnDefinition = "TEXT")
    private String address;

    /** Ward number (Nepali address convention). */
    @Column(name = "ward_no", length = 10)
    private String wardNo;

    @Column(length = 60)
    private String city;

    @Column(length = 40)
    private String district;

    @Column(length = 40)
    private String province;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerType type = CustomerType.INDIVIDUAL;

    /** For corporate customers only. */
    @Column(name = "pan_or_vat", length = 30)
    private String panOrVat;

    /** Opt-in for WhatsApp/SMS marketing. Default false. */
    @Column(name = "consent_sms", nullable = false)
    private Boolean consentSms = false;

    /** Opt-in for email marketing. Default false. */
    @Column(name = "consent_email", nullable = false)
    private Boolean consentEmail = false;

    /** Free-text internal notes (staff only). */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /** Source: 'website', 'walk_in', 'facebook', 'referral', etc. */
    @Column(name = "acquisition_source", length = 30)
    private String acquisitionSource;
}
