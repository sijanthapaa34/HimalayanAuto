package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.security.UserPrincipal;

import java.util.List;
import java.util.UUID;

public interface SupplierService {
    PurchasingDtos.SupplierResponse create(PurchasingDtos.CreateSupplierRequest req, UserPrincipal actor);
    PurchasingDtos.SupplierResponse getById(UUID id);
    PurchasingDtos.SupplierResponse update(UUID id, PurchasingDtos.UpdateSupplierRequest req, UserPrincipal actor);
    List<PurchasingDtos.SupplierResponse> list();
}
