package com.HimalayanAuto.CFMoto.dto.misc;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MiscDtos() {

    public record EmiCalculationRequest(
            @NotNull @Positive BigDecimal vehiclePrice,
            @NotNull @Positive BigDecimal downPayment,
            @NotNull @Positive BigDecimal interestRateAnnual,
            @NotNull @Positive Integer tenureMonths
    ) {}

    public record EmiCalculationResponse(
            BigDecimal vehiclePrice,
            BigDecimal downPayment,
            BigDecimal loanAmount,
            BigDecimal interestRateAnnual,
            Integer tenureMonths,
            BigDecimal monthlyEmi,
            BigDecimal totalPayable,
            BigDecimal totalInterest,
            BigDecimal processingFee,
            BigDecimal onRoadCost
    ) {}

    public record WhatsAppLinkRequest(
            @NotNull UUID motorcycleId,
            String customerName,
            String message
    ) {}

    public record WhatsAppLinkResponse(
            String url,
            String phoneNumber,
            String preFilledMessage
    ) {}

    public record SearchResponse(
            List<SearchResultItem> motorcycles,
            List<SearchResultItem> inventoryItems,
            List<SearchResultItem> customers
    ) {}

    public record SearchResultItem(
            UUID id,
            String type,
            String title,
            String subtitle,
            String url
    ) {}

    public record CmsPageResponse(
            UUID id,
            String slug,
            String title,
            String bodyHtml,
            String seoTitle,
            String seoDescription
    ) {}

    public record DailyLogResponse(
            UUID id,
            LocalDate logDate,
            Instant occurredAt,
            String action,
            String entityType,
            UUID entityId,
            String summary,
            BigDecimal amount,
            String customerName,
            String referenceNo,
            String userName
    ) {}

    //summary for the list of users for management.
    public record UserManagementResponseSummary(
            UUID id,
            String fullName,
            Boolean isActive,
            List<String> roles
    ) {}

    //elaborated version of user details used for specific users.
    public record UserManagementResponse(
            UUID id,
            String email,
            String fullName,
            String phone,
            Boolean isActive,
            List<String> roles,
            Instant lastLoginAt,
            Instant createdAt
    ) {}

    public record CreateUserRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            @NotBlank String fullName,
            String phone,
            List<UUID> roleIds
    ) {}

    public record UpdateUserRequest(
            String fullName,
            String phone,
            List<UUID> roleIds
    ) {}

    public record RoleResponse(
            UUID id,
            String slug,
            String name,
            String description,
            Boolean isSystem,
            List<String> permissions
    ) {}
}
