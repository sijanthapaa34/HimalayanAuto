package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.model.service.Technician;
import com.HimalayanAuto.CFMoto.repository.service.TechnicianRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TechnicianServiceImpl implements com.HimalayanAuto.CFMoto.service.TechnicianService {

    private final TechnicianRepository technicianRepository;

    @Transactional
    @Override
    public ServiceDtos.TechnicianResponse create(ServiceDtos.CreateTechnicianRequest req) {
        Technician t = new Technician();
        t.setFullName(req.fullName().trim());
        t.setPhone(req.phone());
        return ServiceDtos.TechnicianResponse.from(technicianRepository.save(t));
    }

    @Transactional(readOnly = true)
    @Override
    public ServiceDtos.TechnicianResponse getById(UUID id) {
        return ServiceDtos.TechnicianResponse.from(findActive(id));
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ServiceDtos.TechnicianResponse> search(String q, Pageable pageable) {
        String term = (q == null) ? "" : q.trim();   // avoids null-param issues on Postgres
        return technicianRepository.search(term, pageable)
                .map(ServiceDtos.TechnicianResponse::from);
    }

    @Transactional
    @Override
    public void delete(UUID id) {
        Technician t = findActive(id);
        t.setDeletedAt(Instant.now());   // soft delete
    }

    private Technician findActive(UUID id) {
        return technicianRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found ", id));
    }
}