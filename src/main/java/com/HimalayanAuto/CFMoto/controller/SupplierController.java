package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.SupplierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Supplier controller — supplier CRUD.
 *
 * Suppliers provide inventory items (parts + accessories) and motorcycles.
 * Primary supplier for CFMoto Pokhara: Rishi Trade Center Pvt. Ltd.
 */
@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PurchasingDtos.SupplierResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(supplierService.list()));
    }

    @GetMapping("/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    public ResponseEntity<ApiResponse<PurchasingDtos.SupplierResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(supplierService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PurchasingDtos.SupplierResponse>> create(
            @Valid @RequestBody PurchasingDtos.CreateSupplierRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(supplierService.create(request, actor)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<PurchasingDtos.SupplierResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody PurchasingDtos.UpdateSupplierRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(supplierService.update(id, request, actor)));
    }
}
