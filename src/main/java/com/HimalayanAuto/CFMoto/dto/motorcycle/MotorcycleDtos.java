package com.HimalayanAuto.CFMoto.dto.motorcycle;

import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MotorcycleDtos() {

    public record PublicMotorcycleResponse(
            UUID id,
            String stockId,
            String modelName,
            String variantName,
            String brandName,
            String modelSlug,
            String variantSlug,
            String color,
            Integer modelYear,
            BigDecimal sellPrice,
            MotorcycleStatus status,
            String location,
            String imageUrl
    ) {}

    public record StatisticsResponse(
            long totalUnits,
            long inStock,
            long reserved,
            long sold,
            long delivered
    ) {}

    public record MotorcycleResponse(
            UUID id,
            String stockId,
            UUID variantId,
            String modelName,
            String variantName,
            String brandName,
            String engineNo,
            String chassisNo,
            String regNo,
            Integer modelYear,
            String color,
            LocalDate purchaseDate,
            BigDecimal purchasePrice,
            BigDecimal sellPrice,
            Boolean isPricePublished,
            MotorcycleStatus status,
            String location,
            String notes,
            UUID customerId,
            UUID salespersonId,
            java.time.Instant deliveredAt,
            java.time.Instant createdAt,
            List<MotorcycleEventResponse> events
    ) {}

    public record MotorcycleEventResponse(
            UUID id,
            MotorcycleStatus eventType,
            java.time.Instant occurredAt,
            UUID userId,
            String reason
    ) {}

    public record CreateMotorcycleRequest(

            @NotBlank
            @Size(max = 40)
            String name,

            @NotBlank
            @Size(max = 60)
            String brandName,

            @NotNull @Min(1900) @Max(2100)
            Integer modelYear,

            @NotNull @Positive
            Integer displacementCc,

            @NotBlank
            @Size(max = 30)
            String category,

            @NotNull
            MotorcycleStatus status,

            @NotNull
            String variant,

            @Size(max = 17)
            String vin,

            @Size(max = 40)
            String engineNumber,

            @Size(max = 30)
            String regNumber,

            @NotNull @PositiveOrZero
            BigDecimal costPrice,

            @NotNull @Positive
            BigDecimal sellingPrice,

            @PositiveOrZero
            BigDecimal discount,

            @Size(max = 100)
            String warranty,

            @PastOrPresent
            LocalDate purchaseDate,

            String description,

            Boolean publishToWebsite,

            @Size(max = 10)
            List<@NotBlank @Size(max = 255) String> websiteImages,

            String websiteDescription,

            @Size(max = 10)
            List<@NotBlank @Size(max = 150) String> websiteHighlights,

            @DecimalMin("0") @DecimalMax("100")
            BigDecimal websiteDiscountPercent,

            @Size(max = 255)
            String heroImageUrl,

            Boolean isPublished
    ) {}

    public record UpdateMotorcycleRequest(
            String color,
            String regNo,
            String location,
            String notes,
            Boolean isPricePublished
    ) {}

    public record UpdateSellPriceRequest(
            @NotNull BigDecimal sellPrice,
            String reason
    ) {}

    public record ReserveMotorcycleRequest(
            @NotNull UUID customerId,
            UUID salespersonId,
            BigDecimal depositAmount,
            String depositMethod,
            String depositReference,
            Integer holdHours
    ) {}

    public record MotorcycleStatusUpdateRequest(
            @NotNull MotorcycleStatus newStatus,
            String reason
    ) {}

    public record ModelDetailResponse(
            UUID id,
            String name,
            String slug,
            String category,
            Integer displacementCc,
            String brandName,
            String brandSlug,
            String heroImageUrl,
            String description,
            List<VariantResponse> variants,
            List<SpecificationResponse> specifications
    ) {}

    public record VariantResponse(
            UUID id,
            String name,
            String color,
            String colorHex,
            BigDecimal priceNpr,
            List<SpecificationResponse> specifications
    ) {}

    public record SpecificationResponse(
            String key,
            String value,
            String unit,
            String group
    ) {}
}
