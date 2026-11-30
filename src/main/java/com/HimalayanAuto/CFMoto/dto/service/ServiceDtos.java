package com.HimalayanAuto.CFMoto.dto.service;

import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceType;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import com.HimalayanAuto.CFMoto.model.service.Technician;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
            JobCardStatus status,
            ServiceType serviceType,

            UUID customerId,
            String customerName,
            String customerPhone,

            UUID motorcycleId,          // null for unregistered bikes
            String bikeBrand,
            String bikeModel,
            String bikeRegNo,
            String bikeEngineNo,
            String bikeColor,

            UUID serviceAdvisorId,
            String serviceAdvisorName,
            UUID technicianId,          // null if unassigned
            String technicianName,

            Integer odometerKm,
            List<String> complaints,
            String diagnosis,
            String laborDescription,
            Integer timeSpentMinutes,
            Boolean warrantyClaim,
            String internalNotes,

            BigDecimal laborCharge,
            BigDecimal partsTotal,
            BigDecimal total,
            BigDecimal paidAmount,
            UUID saleId,                // null until invoiced

            List<JobCardPartResponse> parts,

            Instant assignedAt,
            Instant completedAt,
            Instant deliveredAt,
            Instant createdAt
    ) {}

    public record JobCardSummaryResponse(
            String jobCardNo,
            JobCardStatus status,
            String customerName,
            String customerPhone,
            String bikeBrand,
            String bikeModel,
            String bikeRegNo,
            String technicianName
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

    public record JobCardSearchCriteria(
            String customer, String technician, JobCardStatus status,
            String jobCardNo, String regNo, LocalDate from, LocalDate to
    ) {}

    /**
     * motorcycleId is optional: a tracked inventory unit copies its snapshot
     * (brand/model/color/reg/chassis/engine) into the card; a walk-in must
     * provide bikeBrand + bikeModel explicitly (validated in the service).
     */
    public record CreateJobCardRequest(

            @NotNull UUID customerId,

            // bike: registered OR walk-in details
            UUID motorcycleId,
            @Valid BikeDetails bikeDetails,

            UUID technicianId,         // optional, can be assigned later

            @Min(0) Integer odometerKm,
            @NotNull ServiceType serviceType,

            @Size(max = 20) List<@NotBlank @Size(max = 300) String> complaints,

            Boolean warrantyClaim,     // null -> false
            @Size(max = 200) String laborDescription,
            @DecimalMin("0.00") BigDecimal laborCharge,
            String internalNotes
    ) {

        public record BikeDetails(
                @NotBlank @Size(max = 50) String brand,
                @NotBlank @Size(max = 80) String model,
                @Size(max = 30) String regNo,
                @Size(max = 50) String engineNo,
                @Size(max = 30) String color
        ) {}

        @JsonIgnore
        @AssertTrue(message = "Provide either motorcycleId or bikeDetails, not both/neither")
        public boolean isBikeValid() {
            return (motorcycleId != null) ^ (bikeDetails != null);
        }

        @JsonIgnore
        @AssertTrue(message = "bikeDetails needs regNo or engineNo")
        public boolean isBikeIdentifierPresent() {
            if (bikeDetails == null) return true;
            return notBlank(bikeDetails.regNo()) || notBlank(bikeDetails.engineNo());
        }

        private static boolean notBlank(String s) {
            return s != null && !s.isBlank();
        }
    }

    public record UpdateJobCardRequest(
            UUID technicianId,
            ServiceType serviceType,
            Integer odometerKm,
            String complaints,
            String diagnosis,
            String laborDescription,
            BigDecimal laborCharge,
            Integer timeSpentMinutes,
            Boolean warrantyClaim,
            String internalNotes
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

    public record CreateTechnicianRequest(
            @NotBlank @Size(max = 100) String fullName,
            @Size(max = 20) String phone
    ) {}

    public record TechnicianResponse(
            UUID id,
            String fullName,
            String phone,
            Instant createdAt
    ) {
        public static TechnicianResponse from(Technician t) {
            return new TechnicianResponse(t.getId(), t.getFullName(), t.getPhone(), t.getCreatedAt());
        }
    }
}
