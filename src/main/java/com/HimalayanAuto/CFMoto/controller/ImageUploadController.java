package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.serviceImpl.LocalImageStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class ImageUploadController {

    private final LocalImageStorageService imageStorage;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE', 'SALES')")
    public ResponseEntity<ApiResponse<UploadResponse>> upload(
            @RequestParam("file") List<MultipartFile> files) {
        List<String> urls = imageStorage.store(files).stream()
                .map(name -> "/uploads/" + name)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(new UploadResponse(urls)));
    }

    public record UploadResponse(List<String> urls) {}
}
