package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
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
 * Stock movement controller — record + view stock changes.
 *
 * Every qty_on_hand change is an immutable StockMovement row.
 * Types: RECEIVE, ISSUE, SALE, ADJUST, TRANSFER, RETURN, DAMAGE.
 *
 * Also the audit trail endpoint: GET history per item.
 */
@RestController
@RequestMapping("/api/stock-movements")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class StockMovementController {

    private final InventoryService inventoryService;

    @PostMapping
    @PreAuthorize("hasAuthority('inventory.adjust_stock') or hasAuthority('inventory.transfer') or hasAuthority('purchasing.receive')")
    public ResponseEntity<ApiResponse<InventoryDtos.StockMovementResponse>> record(
            @Valid @RequestBody InventoryDtos.StockMovementRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(inventoryService.recordMovement(request, actor)));
    }

    @GetMapping("/item/{itemId}")
    @PreAuthorize("hasAuthority('inventory.view_movements') or hasAuthority('inventory.read')")
    public ResponseEntity<ApiResponse<List<InventoryDtos.StockMovementResponse>>> history(
            @PathVariable UUID itemId) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getMovements(itemId)));
    }
}
