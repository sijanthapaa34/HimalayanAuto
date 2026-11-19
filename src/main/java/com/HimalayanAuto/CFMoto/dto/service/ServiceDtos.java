package com.HimalayanAuto.CFMoto.dto.service;

import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceType;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ServiceDtos() {

    public record PublicTestRideRequest(
            @NotBlank String customerName,
            @NotBlank String customerPhone,
            String customerEmail,
            @NotNull UUID motorcycleId,
            UUID interestedVariantId,
            @NotNull Instant scheduledAt,
            Integer durationMinutes,
            String notes
    ) {}

    public record TestRideResponse(
            UUID id,
            UUID customerId,
            String customerName,
            String customerPhone,
            UUID motorcycleId,
            String motorcycleStockId,
            UUID interestedVariantId,
            String interestedVariantName,
            UUID salespersonId,
            String salespersonName,
            Instant scheduledAt,
            Integer durationMinutes,
            TestRideStatus status,
            String licenseNo,
            String agreementUrl,
            String feedbackNotes,
            Integer customerRating,
            Instant completedAt,
            Instant cancelledAt,
            String cancellationReason,
            Instant createdAt
    ) {}

    public record UpdateTestRideRequest(
            UUID salespersonId,
            TestRideStatus status,
            String licenseNo,
            String agreementUrl,
            String feedbackNotes,
            Integer customerRating,
            String cancellationReason
    ) {}

    public record PublicServiceAppointmentRequest(
            @NotBlank String customerName,
            @NotBlank String customerPhone,
            String customerEmail,
            @NotNull UUID motorcycleId,
            String externalBikeDetails,
            @NotNull Instant scheduledAt,
            Integer estimatedDurationMinutes,
            @NotBlank String serviceType,
            @NotBlank String complaint
    ) {}

    public record ServiceAppointmentResponse(
            UUID id,
            UUID customerId,
            String customerName,
            UUID motorcycleId,
            String externalBikeDetails,
            UUID serviceAdvisorId,
            String serviceAdvisorName,
            Instant scheduledAt,
            Integer estimatedDurationMinutes,
            String serviceType,
            String complaint,
            ServiceAppointmentStatus status,
            Instant confirmedAt,
            Instant completedAt,
            Instant cancelledAt,
            String cancellationReason,
            UUID jobCardId,
            Instant createdAt
    ) {}

    public record UpdateServiceAppointmentRequest(
            UUID serviceAdvisorId,
            ServiceAppointmentStatus status,
            String cancellationReason
    ) {}

    // ===== Job Card =====
    // Revised against the real JobCard entity: bike snapshot columns, single
    // labor line (laborDescription + laborCharge), partsTotal/total/paidAmount
    // money model, no per-stage timestamps (only assigned/completed/delivered).

    public record JobCardResponse(
            UUID id,
            String jobCardNo,
            UUID customerId,
            String customerName,
            String customerPhone,
            UUID motorcycleId,
            UUID appointmentId,
            UUID serviceAdvisorId,
            UUID technicianId,
            String technicianName,
            Instant assignedAt,
            Integer odometerKm,
            ServiceType serviceType,
            String bikeBrand,
            String bikeModel,
            String bikeColor,
            String bikeRegNo,
            String bikeChassisNo,
            String bikeEngineNo,
            String complaints,
            String diagnosis,
            String workPerformed,
            String laborDescription,
            BigDecimal laborCharge,
            Integer timeSpentMinutes,
            Boolean warrantyClaim,
            BigDecimal partsTotal,
            BigDecimal total,
            BigDecimal paidAmount,
            JobCardStatus status,
            Instant completedAt,
            Instant deliveredAt,
            UUID saleId,
            String notes,
            List<JobCardPartResponse> parts,
            Instant createdAt
    ) {}

    public record JobCardPartResponse(
            UUID id,
            UUID inventoryItemId,
            String partNo,
            String description,
            Integer qty,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            Boolean stockDeducted,
            Boolean isWarrantyPart,
            UUID addedBy
    ) {}

    /**
     * motorcycleId is optional: a tracked inventory unit copies its snapshot
     * (brand/model/color/reg/chassis/engine) into the card; a walk-in must
     * provide bikeBrand + bikeModel explicitly (validated in the service).
     */
    public record CreateJobCardRequest(
            UUID appointmentId,
            @NotNull UUID customerId,
            UUID motorcycleId,
            String bikeBrand,
            String bikeModel,
            String bikeColor,
            String bikeRegNo,
            String bikeChassisNo,
            String bikeEngineNo,
            @NotNull ServiceType serviceType,
            Integer odometerKm,
            String complaints,
            String laborDescription,
            BigDecimal laborCharge,
            Boolean warrantyClaim,
            String notes
    ) {}

    public record UpdateJobCardRequest(
            UUID technicianId,
            Integer odometerKm,
            String complaints,
            String diagnosis,
            String workPerformed,
            String laborDescription,
            BigDecimal laborCharge,
            Integer timeSpentMinutes,
            String notes
    ) {}

    /**
     * collectedAmount is required when newStatus == DELIVERED and the job
     * total > 0 — delivery records the cash actually collected (JobCard.
     * paidAmount). reason is appended to notes for cancellations.
     */
    public record AdvanceJobCardStatusRequest(
            @NotNull JobCardStatus newStatus,
            String reason,
            BigDecimal collectedAmount
    ) {}

    public record AddJobCardPartRequest(
            @NotNull UUID inventoryItemId,
            @NotNull @Positive Integer qty,
            BigDecimal unitPrice,
            Boolean isWarrantyPart,
            String reason
    ) {}

    /**
     * The entity has ONE labor line (laborDescription + laborCharge), so this
     * request UPSETS it rather than appending: operation → laborDescription,
     * rate (x hoursSpent for HOURLY) → laborCharge, hours → timeSpentMinutes.
     */
    public record AddJobCardLabourRequest(
            @NotBlank String operation,
            @NotNull BigDecimal rate,
            BigDecimal hoursSpent,
            String rateType,
            UUID technicianId,
            String notes
    ) {}

    public record FinalizeJobCardRequest(String notes) {}

    public record StatisticsResponse(
            long totalAppointments,
            long pending,
            long confirmed,
            long completed,
            long cancelled
    ) {}
}
