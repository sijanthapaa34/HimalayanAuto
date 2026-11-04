package com.HimalayanAuto.CFMoto.dto.inquiry;

import com.HimalayanAuto.CFMoto.model.common.enums.InquiryChannel;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record InquiryDtos() {

    public record PublicInquiryRequest(
            @NotBlank String customerName,
            @NotBlank String customerPhone,
            String customerEmail,
            @NotBlank String message,
            String subjectType,
            UUID variantId,
            UUID motorcycleId
    ) {}

    public record InquiryResponse(
            UUID id,
            UUID customerId,
            String customerName,
            String customerPhone,
            UUID assignedTo,
            String assignedToName,
            InquiryChannel channel,
            String subjectType,
            UUID variantId,
            String variantName,
            UUID motorcycleId,
            String motorcycleStockId,
            String message,
            InquiryStatus status,
            Instant acknowledgedAt,
            Instant followUpAt,
            String outcomeNotes,
            Instant createdAt
    ) {}

    public record UpdateInquiryRequest(
            InquiryStatus status,
            String outcomeNotes,
            Instant followUpAt
    ) {}

    public record AssignInquiryRequest(
            @NotNull UUID assignedTo
    ) {}

    public record InquirySummary(
            UUID id,
            String customerName,
            String customerPhone,
            String subjectType,
            InquiryStatus status,
            Instant createdAt,
            Instant followUpAt
    ) {}
}
