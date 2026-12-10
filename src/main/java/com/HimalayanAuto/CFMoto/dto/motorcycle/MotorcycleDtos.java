package com.HimalayanAuto.CFMoto.dto.motorcycle;

import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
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
            BigDecimal sellingPrice,
            MotorcycleStatus status,
            String imageUrl
    ) {}

    public record StatisticsResponse(
            long totalUnits,
            long inStock,
            long reserved,
            long sold,
            long delivered
    ) {}

    public record MotorcycleListResponse(
            UUID id,
            String stockId,
            String modelName,
            String color,
            String vin,
            String engineNo,
            String regNo,
            MotorcycleStatus status,
            BigDecimal sellingPrice,
            BigDecimal costPrice
    ) {}

    public record MotorcycleResponse(
            UUID id,
            String stockId,
            UUID variantId,
            String modelName,
            String variantName,
            String brandName,
            String engineNo,
            String vin,
            String regNo,
            Integer modelYear,
            String color,
            String colorHex,
            LocalDate purchaseDate,
            BigDecimal costPrice,
            BigDecimal displacement,
            String warranty,
            BigDecimal sellingPrice,
            String description,
            Boolean isPricePublished,
            MotorcycleStatus status,
            String notes,
            UUID customerId,
            UUID salespersonId,
            Instant deliveredAt,
            Instant createdAt,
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

            @NotNull @Valid
            BrandRequest brand,
            @NotNull @Valid
            ModelRequest model,
            @NotNull @Valid
            VariantRequest variant,
            @NotNull @Valid
            StockRequest motorcycle
    ) {

        public record BrandRequest(
                @NotNull
                String name,
                String logoUrl,
                String description,
                Integer displayOrder
        ) {}

        public record ModelRequest(
                @NotNull
                String name,
                Integer modelYear,
                BigDecimal displacement,
                String category,
                String warranty,
                String description,
                String websiteDescription,
                Boolean isActive,
                Boolean isPublished
        ) {}

        public record VariantRequest(
                @NotNull
                String name,
                String color,
                String colorHex,
                BigDecimal priceNpr,
                BigDecimal sellingPrice,
                Boolean isPublished,
                Integer displayOrder,
                List<CreateSpecificationRequest> specifications
        ) {}
        public record CreateSpecificationRequest(
                String key,
                String value,
                String unit,
                String group,
                Integer displayOrder
        ) {}

        public record StockRequest(
                @NotBlank @Size(max = 40)
                String engineNo,
                @NotBlank @Size(max = 17)
                String vin,
                @Size(max = 20)
                String regNo,
                @NotNull @Min(1900) @Max(2100)
                Integer modelYear,
                @NotNull @PastOrPresent
                LocalDate purchaseDate,
                @NotNull @PositiveOrZero
                BigDecimal costPrice,
                @PositiveOrZero
                BigDecimal sellingPrice,
                Boolean isPricePublished,
                String notes
        ) {}
    }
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
            BigDecimal displacement,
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
