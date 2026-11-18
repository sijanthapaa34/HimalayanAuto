package com.HimalayanAuto.CFMoto.dto.customer;

import com.HimalayanAuto.CFMoto.model.common.enums.CustomerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerDtos() {

    public record CustomerResponse(
            UUID id,
            String name,
            String phone,
            String email,
            String address,
            String wardNo,
            String city,
            String district,
            String province,
            CustomerType type,
            String panOrVat,
            Boolean consentSms,
            Boolean consentEmail,
            String notes,
            String acquisitionSource,
            java.time.Instant createdAt
    ) {}

    public record CreateCustomerRequest(
            @NotBlank String name,
            @NotBlank String phone,
            String email,
            String address,
            String wardNo,
            String city,
            String district,
            String province,
            CustomerType type,
            String panOrVat,
            Boolean consentSms,
            Boolean consentEmail,
            String notes,
            String acquisitionSource
    ) {}

    public record UpdateCustomerRequest(
            String name,
            String email,
            String address,
            String wardNo,
            String city,
            String district,
            String province,
            CustomerType type,
            String panOrVat,
            Boolean consentSms,
            Boolean consentEmail,
            String notes
    ) {}

    public record CustomerSummary(
            UUID id,
            String name,
            String phone,
            CustomerType type,
            Integer inquiryCount,
            Integer purchaseCount,
            java.time.Instant lastInteractionAt
    ) {}

    public record StatisticsResponse(
            long totalSpareParts,
            BigDecimal stockValue,
            long lowStock,
            long outOfStock
    ) {}

}
