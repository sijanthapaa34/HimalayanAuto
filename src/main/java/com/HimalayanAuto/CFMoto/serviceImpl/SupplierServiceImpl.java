package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.PurchasingMapper;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.SupplierService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepo;
    private final PurchasingMapper mapper;

    @Override
    public PurchasingDtos.SupplierResponse create(PurchasingDtos.CreateSupplierRequest req, UserPrincipal actor) {
        Supplier supplier = new Supplier();
        supplier.setName(req.name());
        supplier.setPan(req.pan());
        supplier.setPhone(req.phone());
        supplier.setEmail(req.email());
        supplier.setAddress(req.address());
        supplier.setContactPerson(req.contactPerson());
        supplier.setContactPhone(req.contactPhone());
        supplier.setNotes(req.notes());
        supplier.setIsActive(true);
        supplier = supplierRepo.save(supplier);
        log.info("Supplier created: {} by {}", supplier.getName(), actor.getUsername());
        return mapper.toSupplierResponse(supplier);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchasingDtos.SupplierResponse getById(UUID id) {
        return mapper.toSupplierResponse(supplierRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", id)));
    }

    @Override
    public PurchasingDtos.SupplierResponse update(UUID id, PurchasingDtos.UpdateSupplierRequest req, UserPrincipal actor) {
        Supplier supplier = supplierRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
        if (req.name() != null) supplier.setName(req.name());
        if (req.pan() != null) supplier.setPan(req.pan());
        if (req.phone() != null) supplier.setPhone(req.phone());
        if (req.email() != null) supplier.setEmail(req.email());
        if (req.address() != null) supplier.setAddress(req.address());
        if (req.contactPerson() != null) supplier.setContactPerson(req.contactPerson());
        if (req.contactPhone() != null) supplier.setContactPhone(req.contactPhone());
        if (req.isActive() != null) supplier.setIsActive(req.isActive());
        if (req.notes() != null) supplier.setNotes(req.notes());
        supplier = supplierRepo.save(supplier);
        return mapper.toSupplierResponse(supplier);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurchasingDtos.SupplierListResponse> list(
            String search,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        String keyword = search == null || search.isBlank()
                ? null
                : search.trim();

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return supplierRepo
                .searchActiveSuppliers(keyword, pageable)
                .map(mapper::toSupplierListResponse);
    }
}
