package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inquiry.InquiryDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.InquiryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Inquiry controller — customer inquiries from any channel.
 *
 * Public: POST /api/inquiries/public (submit from website — no auth)
 * Admin: GET list, PUT update, PATCH assign, GET pending follow-ups
 */
@RestController
@RequestMapping("/api/inquiries")
@RequiredArgsConstructor
public class InquiryController {

    private final InquiryService inquiryService;

    /** POST /api/inquiries/public — public submission (no auth, rate-limited). */
    @PostMapping("/public")
    public ResponseEntity<ApiResponse<InquiryDtos.InquiryResponse>> submitPublic(
            @Valid @RequestBody InquiryDtos.PublicInquiryRequest request) {
        return ResponseEntity.ok(ApiResponse.created(inquiryService.submitPublic(request)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('inquiries.read')")
    public ResponseEntity<ApiResponse<PagedResponse<InquiryDtos.InquiryResponse>>> list(
            @RequestParam(required = false) UUID assignedTo,
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(inquiryService.list(assignedTo, status, page, size)));
    }

    @GetMapping("/pending-follow-ups")
    @PreAuthorize("hasAuthority('inquiries.read')")
    public ResponseEntity<ApiResponse<List<InquiryDtos.InquirySummary>>> pendingFollowUps(
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inquiryService.getPendingFollowUps(actor)));
    }

    @GetMapping("/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    @PreAuthorize("hasAuthority('inquiries.read')")
    public ResponseEntity<ApiResponse<InquiryDtos.InquiryResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(inquiryService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('inquiries.write')")
    public ResponseEntity<ApiResponse<InquiryDtos.InquiryResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody InquiryDtos.UpdateInquiryRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inquiryService.update(id, request, actor)));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('inquiries.assign')")
    public ResponseEntity<ApiResponse<InquiryDtos.InquiryResponse>> assign(
            @PathVariable UUID id,
            @Valid @RequestBody InquiryDtos.AssignInquiryRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(inquiryService.assign(id, request, actor)));
    }
}
