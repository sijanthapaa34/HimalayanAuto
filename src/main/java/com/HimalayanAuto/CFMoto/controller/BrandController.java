package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.service.BrandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/catalog/brands")
@RequiredArgsConstructor
public class BrandController {
    private final BrandService brandService;

    @PostMapping
    public ResponseEntity<CatalogDtos.BrandResponse> create(@Valid @RequestBody CatalogDtos.CreateBrandRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(brandService.create(req));
    }

    @GetMapping
    public List<CatalogDtos.BrandResponse> list() { return brandService.list(); }

    @PutMapping("/{slug}")
    public CatalogDtos.BrandResponse update(@PathVariable String slug, @Valid @RequestBody CatalogDtos.UpdateBrandRequest req) {
        return brandService.update(slug, req);
    }

    @DeleteMapping("/{slug}")
    public ResponseEntity<Void> delete(@PathVariable String slug) {
        brandService.softDelete(slug);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/options")
    public Map<String, String> options() {
        return brandService.getAllBrands();
    }
}
