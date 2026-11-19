package com.HimalayanAuto.CFMoto.dto.motorcycle;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class BrandDtos {
    public record BrandUpdateRequest(

            String name,

            String logoUrl,

            String description,

            Integer displayOrder
    ) {}

    public record BrandResponse(

            String name,

            String logoUrl,

            String description,

            Integer displayOrder
    ) {}
}
