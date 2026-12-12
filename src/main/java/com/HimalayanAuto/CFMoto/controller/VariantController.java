package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.service.VariantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/catalog/variants")
@RequiredArgsConstructor
public class VariantController {

    private final VariantService variantService;

    @PostMapping
    public ResponseEntity<CatalogDtos.VariantResponse> create(
            @Valid @RequestBody CatalogDtos.CreateVariantRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(variantService.create(req));
    }

    @GetMapping
    public ResponseEntity<List<CatalogDtos.VariantResponse>> list() {
        return ResponseEntity.status(HttpStatus.OK).body(variantService.list());
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CatalogDtos.VariantResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody CatalogDtos.UpdateVariantRequest req) {
        return ResponseEntity.ok(variantService.update(id, req));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        variantService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{model_slug}")
    public ResponseEntity<List<CatalogDtos.VariantResponse>> listByModel(@PathVariable String model_slug) {
        return ResponseEntity.status(HttpStatus.OK).body(variantService.getVariantsByModelSlug(model_slug));
    }

    @PostMapping("/{id}/update")
    public ResponseEntity<CatalogDtos.VariantResponse> update(
            @Valid @RequestBody CatalogDtos.UpdateVariantRequest req, @PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(variantService.update(req, id));
    }
}