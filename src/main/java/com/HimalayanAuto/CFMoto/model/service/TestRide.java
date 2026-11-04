package com.HimalayanAuto.CFMoto.model.service;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Test ride booking.
 *
 * Source channels:
 *  - Public website /test-ride page (no auth required)
 *  - Salesperson-created on behalf of walk-in customer
 *  - Conversion from an Inquiry (subject_type='test_ride')
 *
 * The booking references:
 *  - customer_id (the rider)
 *  - motorcycle_id (the DEMO unit, not the unit they may eventually buy)
 *  - salesperson_id (staff accompanying or responsible)
 *
 * License verification and agreement signature are required before
 * IN_PROGRESS. The agreement PDF is stored on object storage; URL captured here.
 */
@Entity
@Table(name = "test_rides")
@Getter
@Setter
public class TestRide extends BaseEntity {

    @Column(name = "customer_id", nullable = false, columnDefinition = "UUID")
    private UUID customerId;

    /** The DEMO motorcycle used for the ride (not the unit the customer may buy). */
    @Column(name = "motorcycle_id", nullable = false, columnDefinition = "UUID")
    private UUID motorcycleId;

    /** Optional: which variant the customer is considering buying. */
    @Column(name = "interested_variant_id", columnDefinition = "UUID")
    private UUID interestedVariantId;

    @Column(name = "salesperson_id", columnDefinition = "UUID")
    private UUID salespersonId;

    @Column(name = "scheduled_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant scheduledAt;

    @Column(name = "duration_minutes")
    private Integer durationMinutes = 30;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TestRideStatus status = TestRideStatus.REQUESTED;

    /** Customer's driving license number (required for IN_PROGRESS). */
    @Column(name = "license_no", length = 40)
    private String licenseNo;

    /** URL to signed agreement PDF on object storage. */
    @Column(name = "agreement_url", length = 255)
    private String agreementUrl;

    /** Staff notes post-ride. */
    @Column(name = "feedback_notes", columnDefinition = "TEXT")
    private String feedbackNotes;

    /** Customer rating 1-5 (collected post-ride). */
    @Column(name = "customer_rating")
    private Integer customerRating;

    @Column(name = "completed_at", columnDefinition = "TIMESTAMPTZ")
    private Instant completedAt;

    @Column(name = "cancelled_at", columnDefinition = "TIMESTAMPTZ")
    private Instant cancelledAt;

    @Column(name = "cancellation_reason", length = 200)
    private String cancellationReason;
}
