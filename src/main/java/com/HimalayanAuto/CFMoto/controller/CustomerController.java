package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.common.dto.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.customer.CustomerDtos;
import com.HimalayanAuto.CFMoto.security.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Customer controller — customer CRUD + search.
 *
 * Customers are deduped by phone number (partial unique index).
 *
 * Permission: customers.read for GET, customers.write for POST/PUT/DELETE.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('customers.read')")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<CustomerDtos.CustomerResponse>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.list(search, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('customers.write')")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerResponse>> create(
            @Valid @RequestBody CustomerDtos.CreateCustomerRequest request) {
        return ResponseEntity.ok(ApiResponse.created(customerService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('customers.write')")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerDtos.UpdateCustomerRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.update(id, request, actor)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('customers.write')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        customerService.delete(id, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
