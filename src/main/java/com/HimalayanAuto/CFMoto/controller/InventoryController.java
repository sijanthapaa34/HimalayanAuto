package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Inventory controller — unified inventory management for BOTH parts + accessories.
 *
 * Use AccessoriesController or SparesController for type-filtered convenience endpoints.
 * Use this controller for cross-type operations: list all, list by any type,
 * low-stock alerts across all items, category management.
 */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    // ===== Public =====

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<InventoryDtos.PublicInventoryItemResponse>>> listPublic(
            @RequestParam(required = false) InventoryItemType type) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listPublic(type)));
    }

    @GetMapping("/public/categories")
    public ResponseEntity<ApiResponse<List<InventoryDtos.CategoryResponse>>> categories() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listCategories()));
    }

    @GetMapping("/public/categories/{itemType}")
    public ResponseEntity<ApiResponse<List<InventoryDtos.CategoryResponse>>> categoriesByType(
            @PathVariable InventoryItemType itemType) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listCategoriesByType(itemType)));
    }

    // ===== Admin =====

    @GetMapping
    @PreAuthorize("hasAuthority('inventory.read') or hasAuthority('inventory.read_cost')")
    public ResponseEntity<ApiResponse<PagedResponse<InventoryDtos.InventoryItemResponse>>> list(
            @RequestParam(required = false) InventoryItemType itemType,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
            inventoryService.list(itemType, categoryId, search, lowStockOnly, page, size)));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAuthority('inventory.read')")
    public ResponseEntity<ApiResponse<List<InventoryDtos.LowStockAlert>>> lowStock() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getLowStockAlerts()));
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('inventory.read')")
    public ResponseEntity<ApiResponse<List<InventoryDtos.CategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listCategories()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.read') or hasAuthority('inventory.read_cost')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('inventory.write')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> create(
            @Valid @RequestBody InventoryDtos.CreateInventoryItemRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(inventoryService.create(request, actor)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.write')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryDtos.UpdateInventoryItemRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.update(id, request, actor)));
    }

    @PatchMapping("/{id}/pricing")
    @PreAuthorize("hasAuthority('inventory.set_selling')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> updatePricing(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryDtos.UpdatePricingRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.updatePricing(id, request, actor)));
    }

    @PatchMapping("/{id}/cost-price")
    @PreAuthorize("hasAuthority('inventory.set_cost')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> updateCostPrice(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryDtos.UpdateCostPriceRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.updateCostPrice(id, request, actor)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.write')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        inventoryService.delete(id, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
