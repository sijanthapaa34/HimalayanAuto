package com.HimalayanAuto.CFMoto.dto.service;

import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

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

    public record JobCardResponse(
            UUID id,
            String jcNo,
            UUID appointmentId,
            UUID customerId,
            String customerName,
            UUID motorcycleId,
            String externalBikeDetails,
            UUID serviceAdvisorId,
            String serviceAdvisorName,
            UUID technicianId,
            String technicianName,
            Instant createdAtTs,
            Instant scheduledDelivery,
            String complaint,
            String diagnosis,
            String recommendedWork,
            JobCardStatus status,
            Integer intakeMileageKm,
            String intakeFuelLevel,
            String intakeAccessories,
            BigDecimal partsTotal,
            BigDecimal labourTotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal grandTotal,
            Instant diagnosingAt,
            Instant awaitingApprovalAt,
            Instant approvedAt,
            Instant inProgressAt,
            Instant qualityCheckAt,
            Instant readyAt,
            Instant deliveredAt,
            UUID serviceSaleId,
            String notes,
            List<JobCardPartResponse> parts,
            List<JobCardLabourResponse> labours,
            List<JobCardEventResponse> events
    ) {}

    public record JobCardPartResponse(
            UUID id,
            UUID inventoryItemId,
            String itemSku,
            String description,
            Integer qty,
            BigDecimal unitPrice,
            BigDecimal lineDiscount,
            BigDecimal lineTotal,
            UUID consumedBy,
            String consumedByName,
            Instant consumedAt
    ) {}

    public record JobCardLabourResponse(
            UUID id,
            String operation,
            String serviceCode,
            String rateType,
            BigDecimal hoursSpent,
            BigDecimal rate,
            BigDecimal lineTotal,
            UUID technicianId,
            String technicianName,
            Instant startedAt,
            Instant completedAt,
            String notes
    ) {}

    public record JobCardEventResponse(
            JobCardStatus status,
            Instant timestamp,
            String notes
    ) {}

    public record CreateJobCardRequest(
            UUID appointmentId,
            @NotNull UUID customerId,
            @NotNull UUID motorcycleId,
            String externalBikeDetails,
            @NotNull UUID serviceAdvisorId,
            UUID technicianId,
            Instant scheduledDelivery,
            @NotBlank String complaint,
            Integer intakeMileageKm,
            String intakeFuelLevel,
            String intakeAccessories,
            String notes
    ) {}

    public record UpdateJobCardRequest(
            UUID technicianId,
            Instant scheduledDelivery,
            String diagnosis,
            String recommendedWork,
            String notes,
            Integer intakeMileageKm,
            String intakeFuelLevel,
            String intakeAccessories
    ) {}

    public record AdvanceJobCardStatusRequest(
            @NotNull JobCardStatus newStatus,
            String reason
    ) {}

    public record AddJobCardPartRequest(
            @NotNull UUID inventoryItemId,
            @NotNull Integer qty,
            BigDecimal unitPrice,
            BigDecimal lineDiscount,
            String notes
    ) {}

    public record AddJobCardLabourRequest(
            @NotBlank String operation,
            String serviceCode,
            String rateType,
            BigDecimal hoursSpent,
            @NotNull BigDecimal rate,
            UUID technicianId,
            String notes
    ) {}

    public record FinalizeJobCardRequest(
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            String notes
    ) {}
}
