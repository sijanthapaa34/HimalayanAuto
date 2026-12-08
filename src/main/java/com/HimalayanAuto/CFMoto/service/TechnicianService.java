package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public interface TechnicianService {
    @Transactional
    ServiceDtos.TechnicianResponse create(ServiceDtos.CreateTechnicianRequest req);

    @Transactional(readOnly = true)
    ServiceDtos.TechnicianResponse getById(UUID id);

    @Transactional(readOnly = true)
    Page<ServiceDtos.TechnicianResponse> search(String q, Pageable pageable);

    @Transactional
    void deactivate(UUID id);

    @Transactional
    ServiceDtos.TechnicianResponse setActive(UUID id, boolean active);
}
