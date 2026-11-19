package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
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
public class StockMovementController {

    private final InventoryService inventoryService;


    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<InventoryDtos.StockMovementResponse>>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size)
//            @RequestParam(defaultValue = "0") @Min(0) int page,
//            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size)
            {
                return ResponseEntity.ok(ApiResponse.ok(inventoryService.listStockMovement(type, search, page, size))
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<InventoryDtos.StockMovementResponse>> record(
            @Valid @RequestBody InventoryDtos.StockMovementRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(inventoryService.recordMovement(request, actor)));
    }

    @GetMapping("/item/{itemId}")
    public ResponseEntity<ApiResponse<List<InventoryDtos.StockMovementResponse>>> history(
            @PathVariable UUID itemId) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getMovements(itemId)));
    }
}
