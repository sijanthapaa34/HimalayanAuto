package com.HimalayanAuto.CFMoto.model.crm;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryChannel;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryStatus;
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
 * Customer inquiry from any channel.
 *
 * Inquiries are the top of the sales funnel. Each inquiry is auto-assigned
 * round-robin to a salesperson on creation. The salesperson sees it in their
 * dashboard inbox and must acknowledge within a target SLA (default 4 hours).
 *
 * If a customer submits multiple inquiries over time, all are linked via
 * the customerId. The CRM view shows the full history per customer.
 */
@Entity
@Table(name = "inquiries")
@Getter
@Setter
public class Inquiry extends BaseEntity {

    @Column(name = "customer_id", nullable = false, columnDefinition = "UUID")
    private UUID customerId;

    /** Salesperson assigned (round-robin on creation). */
    @Column(name = "assigned_to", columnDefinition = "UUID")
    private UUID assignedTo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InquiryChannel channel;

    /** What the customer asked about: 'model_inquiry', 'test_ride', 'financing', 'parts', 'service'. */
    @Column(name = "subject_type", nullable = false, length = 30)
    private String subjectType;

    /** Optional: which motorcycle variant the inquiry is about. */
    @Column(name = "variant_id", columnDefinition = "UUID")
    private UUID variantId;

    /** Optional: which specific motorcycle unit (if asking about stock). */
    @Column(name = "motorcycle_id", columnDefinition = "UUID")
    private UUID motorcycleId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InquiryStatus status = InquiryStatus.NEW;

    /** When the assigned salesperson first acknowledged. */
    @Column(name = "acknowledged_at", columnDefinition = "TIMESTAMPTZ")
    private Instant acknowledgedAt;

    /** Next follow-up scheduled for. Drives the salesperson's task list. */
    @Column(name = "follow_up_at", columnDefinition = "TIMESTAMPTZ")
    private Instant followUpAt;

    /** Free-text outcome notes from the salesperson. */
    @Column(name = "outcome_notes", columnDefinition = "TEXT")
    private String outcomeNotes;
}
