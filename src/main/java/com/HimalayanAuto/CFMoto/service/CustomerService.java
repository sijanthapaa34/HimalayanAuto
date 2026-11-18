package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.customer.CustomerDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.UUID;

public interface CustomerService {
    CustomerDtos.CustomerResponse create(CustomerDtos.CreateCustomerRequest req);
    CustomerDtos.CustomerResponse getById(UUID id);
    CustomerDtos.CustomerResponse update(UUID id, CustomerDtos.UpdateCustomerRequest req, UserPrincipal actor);
    void delete(UUID id, UserPrincipal actor);
    PagedResponse<CustomerDtos.CustomerResponse> list(String search, int page, int size);

    CustomerDtos.StatisticsResponse getStatistics();
}
