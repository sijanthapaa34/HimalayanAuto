package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.ServiceMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.service.TestRide;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.service.TestRideRepository;
import com.HimalayanAuto.CFMoto.service.TestRideService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TestRideServiceImpl implements TestRideService {

    private final TestRideRepository testRideRepo;
    private final CustomerRepository customerRepo;
    private final ServiceMapper mapper;

    @Override
    public ServiceDtos.TestRideResponse submitPublic(ServiceDtos.PublicTestRideRequest req) {
        Customer customer = customerRepo.findByPhoneAndDeletedAtIsNull(req.customerPhone())
                .orElseGet(() -> {
                    Customer c = new Customer();
                    c.setName(req.customerName());
                    c.setPhone(req.customerPhone());
                    c.setEmail(req.customerEmail());
                    c.setAcquisitionSource("website");
                    return customerRepo.save(c);
                });

        TestRide tr = new TestRide();
        tr.setCustomerId(customer.getId());
        tr.setMotorcycleId(req.motorcycleId());
        tr.setInterestedVariantId(req.interestedVariantId());
        tr.setScheduledAt(req.scheduledAt());
        tr.setDurationMinutes(req.durationMinutes() != null ? req.durationMinutes() : 30);
        tr.setStatus(TestRideStatus.REQUESTED);
        tr = testRideRepo.save(tr);
        log.info("Test ride booked: {} for {}", tr.getId(), customer.getPhone());
        return mapper.toTestRideResponse(tr);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceDtos.TestRideResponse getById(UUID id) {
        return mapper.toTestRideResponse(testRideRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestRide", id)));
    }

    @Override
    public ServiceDtos.TestRideResponse update(UUID id, ServiceDtos.UpdateTestRideRequest req, UserPrincipal actor) {
        TestRide tr = testRideRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestRide", id));
        if (req.salespersonId() != null) tr.setSalespersonId(req.salespersonId());
        if (req.status() != null) {
            tr.setStatus(req.status());
            if (req.status() == TestRideStatus.COMPLETED) tr.setCompletedAt(Instant.now());
            if (req.status().name().startsWith("CANCELLED")) {
                tr.setCancelledAt(Instant.now());
                tr.setCancellationReason(req.cancellationReason());
            }
        }
        if (req.licenseNo() != null) tr.setLicenseNo(req.licenseNo());
        if (req.agreementUrl() != null) tr.setAgreementUrl(req.agreementUrl());
        if (req.feedbackNotes() != null) tr.setFeedbackNotes(req.feedbackNotes());
        if (req.customerRating() != null) tr.setCustomerRating(req.customerRating());
        tr = testRideRepo.save(tr);
        return mapper.toTestRideResponse(tr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceDtos.TestRideResponse> listByDateRange(UUID salespersonId, TestRideStatus status,
                                                                Instant start, Instant end) {
        return testRideRepo.findByDateRange(salespersonId,
                status != null ? status.name() : null, start, end).stream()
                .map(mapper::toTestRideResponse).toList();
    }
}
