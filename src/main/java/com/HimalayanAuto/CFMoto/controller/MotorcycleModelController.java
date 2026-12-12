package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.service.MotorcycleModelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/catalog/models")
@RequiredArgsConstructor
public class MotorcycleModelController {

    private final MotorcycleModelService modelService;

    @PostMapping
    public ResponseEntity<CatalogDtos.ModelResponse> create(
            @Valid @RequestBody CatalogDtos.CreateModelRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(modelService.create(req));
    }

    @GetMapping
    public ResponseEntity<List<CatalogDtos.ModelResponse>> list() {
        return ResponseEntity.ok(modelService.list());
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CatalogDtos.ModelResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody CatalogDtos.UpdateModelRequest req) {
        return ResponseEntity.ok(modelService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        modelService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // GET /api/catalog/models/by-brand/acme-slug  ->  { "450sr": "450SR", "800mt": "800MT" }
    @GetMapping("/by-brand/{brandSlug}")
    public Map<String, String> modelsByBrand(@PathVariable String brandSlug) {
        return modelService.getModelsByBrandSlug(brandSlug);
    }

    // GET /api/catalog/models/450sr  ->  full ModelResponse (includes id)
    @GetMapping("/{slug}")
    public CatalogDtos.ModelResponse getBySlug(@PathVariable String slug) {
        return modelService.getModelBySlug(slug);
    }
}