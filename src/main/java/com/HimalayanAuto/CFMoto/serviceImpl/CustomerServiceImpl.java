package com.HimalayanAuto.CFMoto.serviceImpl;


import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.customer.CustomerDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.CustomerMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.CustomerType;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepo;
    private final CustomerMapper mapper;

    @Override
    public CustomerDtos.CustomerResponse create(CustomerDtos.CreateCustomerRequest req) {
        // Dedup by phone — if customer with this phone exists, return existing
        Customer existing = customerRepo.findByPhoneAndDeletedAtIsNull(req.phone()).orElse(null);
        if (existing != null) {
            throw new BusinessException("DUPLICATE_CUSTOMER", "Customer with phone " + req.phone() + " already exists");
        }

        Customer customer = createCustomer(req);

        customer = customerRepo.save(customer);
        log.info("Customer created: {} ({})", customer.getName(), customer.getPhone());
        return mapper.toResponse(customer);
    }


    @Override
    @Transactional(readOnly = true)
    public CustomerDtos.CustomerResponse getById(UUID id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Override
    public CustomerDtos.CustomerResponse update(UUID id, CustomerDtos.UpdateCustomerRequest req, UserPrincipal actor) {
        Customer customer = findOrThrow(id);
        if (req.name() != null) customer.setName(req.name());
        if (req.email() != null) customer.setEmail(req.email());
        if (req.address() != null) customer.setAddress(req.address());
        if (req.wardNo() != null) customer.setWardNo(req.wardNo());
        if (req.city() != null) customer.setCity(req.city());
        if (req.district() != null) customer.setDistrict(req.district());
        if (req.province() != null) customer.setProvince(req.province());
        if (req.type() != null) customer.setType(req.type());
        if (req.panOrVat() != null) customer.setPanOrVat(req.panOrVat());
        if (req.consentSms() != null) customer.setConsentSms(req.consentSms());
        if (req.consentEmail() != null) customer.setConsentEmail(req.consentEmail());
        if (req.notes() != null) customer.setNotes(req.notes());
        customer = customerRepo.save(customer);
        return mapper.toResponse(customer);
    }

    @Override
    public void delete(UUID id, UserPrincipal actor) {
        Customer customer = customerRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
        customer.setDeletedAt(Instant.now());
        customerRepo.save(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CustomerDtos.CustomerResponse> list(String search, int page, int size) {
        Page<Customer> result = customerRepo.findBySearch(search, PageRequest.of(page, size));
        List<CustomerDtos.CustomerResponse> content = result.getContent().stream()
                .map(mapper::toResponse)
                .toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    private Customer findOrThrow(UUID id) {
        return customerRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    private static @NonNull Customer createCustomer(CustomerDtos.CreateCustomerRequest req) {
        Customer customer = new Customer();
        customer.setName(req.name());
        customer.setPhone(req.phone());
        customer.setEmail(req.email());
        customer.setAddress(req.address());
        customer.setWardNo(req.wardNo());
        customer.setCity(req.city());
        customer.setDistrict(req.district());
        customer.setProvince(req.province());
        customer.setType(
                req.type() != null ? req.type() : CustomerType.INDIVIDUAL
        );
        customer.setPanOrVat(req.panOrVat());
        customer.setConsentSms(req.consentSms() != null && req.consentSms());
        customer.setConsentEmail(req.consentEmail() != null && req.consentEmail());
        customer.setNotes(req.notes());
        customer.setAcquisitionSource(req.acquisitionSource());
        return customer;
    }

    @Override
    public CustomerDtos.StatisticsResponse getStatistics() {
        // TODO: Build statistics

        return null;
    }
}
