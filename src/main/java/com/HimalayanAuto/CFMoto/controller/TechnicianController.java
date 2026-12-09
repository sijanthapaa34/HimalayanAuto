package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.service.TechnicianService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/technicians")
@RequiredArgsConstructor
public class TechnicianController {

    private final TechnicianService technicianService;

    //testing done.
    @PostMapping
    public ResponseEntity<ApiResponse<ServiceDtos.TechnicianResponse>> create(
            @Valid @RequestBody ServiceDtos.CreateTechnicianRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(technicianService.create(request)));
    }

    //testing done.
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDtos.TechnicianResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(technicianService.getById(id)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ServiceDtos.TechnicianResponse>>> search(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "fullName") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(technicianService.search(q, pageable)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        technicianService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<ApiResponse<ServiceDtos.TechnicianResponse>> setActive(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.SetTechnicianActiveRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                technicianService.setActive(id, request.active())
        ));
    }
}