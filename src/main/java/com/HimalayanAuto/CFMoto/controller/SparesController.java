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
 * Spares controller — manages SPARE_PART-type inventory items.
 *
 * Spare parts = brake pads, oil filters, chain kits, spark plugs, gaskets, etc.
 * Components for repair & maintenance (NOT rider gear).
 *
 * This is a filtered view of the unified inventory_items table where
 * item_type = 'SPARE_PART'. The InventoryController handles the full table;
 * this controller provides spare-part-specific convenience endpoints
 * including compatibility lookup (which bikes a part fits).
 */
@RestController
@RequestMapping("/api/spares")
@RequiredArgsConstructor
public class SparesController {

    private final InventoryService inventoryService;

    // ===== Public =====

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<InventoryDtos.PublicInventoryItemResponse>>> listPublic() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listPublic(InventoryItemType.SPARE_PART)));
    }

    // ===== Admin =====

    @GetMapping
    @PreAuthorize("hasAuthority('inventory.read') or hasAuthority('inventory.read_cost')")
    public ResponseEntity<ApiResponse<PagedResponse<InventoryDtos.InventoryItemResponse>>> list(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
            inventoryService.list(InventoryItemType.SPARE_PART, categoryId, search, lowStockOnly, page, size)));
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
        // Force item_type = SPARE_PART
        return ResponseEntity.ok(ApiResponse.created(inventoryService.create(
            new InventoryDtos.CreateInventoryItemRequest(
                InventoryItemType.SPARE_PART, request.categoryId(), request.sku(), request.barcode(),
                request.name(), request.brand(), request.manufacturerPartNo(),
                request.costPrice(), request.sellingPrice(), request.minPrice(),
                request.minStock(), request.maxStock(), request.location(),
                request.warrantyMonths(), request.imageUrl(), request.description(),
                request.attributes(), request.defaultSupplierId(), request.isPublished(),
                request.compatibleModelIds()
            ), actor)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.write')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryDtos.UpdateInventoryItemRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.update(id, request, actor)));
    }

    @PatchMapping("/{id}/cost-price")
    @PreAuthorize("hasAuthority('inventory.set_cost')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> updateCostPrice(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryDtos.UpdateCostPriceRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.updateCostPrice(id, request, actor)));
    }

    @PatchMapping("/{id}/pricing")
    @PreAuthorize("hasAuthority('inventory.set_selling')")
    public ResponseEntity<ApiResponse<InventoryDtos.InventoryItemResponse>> updatePricing(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryDtos.UpdatePricingRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.updatePricing(id, request, actor)));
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
