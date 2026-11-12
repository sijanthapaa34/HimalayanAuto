package com.HimalayanAuto.CFMoto.serviceImpl;


import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inquiry.InquiryDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.InquiryMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryChannel;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryStatus;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.crm.Inquiry;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.crm.InquiryRepository;
import com.HimalayanAuto.CFMoto.service.InquiryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
public class InquiryServiceImpl implements InquiryService {

    private final InquiryRepository inquiryRepo;
    private final CustomerRepository customerRepo;
    private final InquiryMapper mapper;

    @Override
    public InquiryDtos.InquiryResponse submitPublic(InquiryDtos.PublicInquiryRequest req) {
        // Find or create customer by phone
        Customer customer = customerRepo.findByPhoneAndDeletedAtIsNull(req.customerPhone())
                .orElseGet(() -> {
                    Customer c = new Customer();
                    c.setName(req.customerName());
                    c.setPhone(req.customerPhone());
                    c.setEmail(req.customerEmail());
                    c.setAcquisitionSource("website");
                    return customerRepo.save(c);
                });

        Inquiry inquiry = new Inquiry();
        inquiry.setCustomerId(customer.getId());
        inquiry.setChannel(InquiryChannel.WEBSITE_FORM);
        inquiry.setSubjectType(req.subjectType() != null ? req.subjectType() : "general");
        inquiry.setVariantId(req.variantId());
        inquiry.setMotorcycleId(req.motorcycleId());
        inquiry.setMessage(req.message());
        inquiry.setStatus(InquiryStatus.NEW);
        // TODO: Round-robin assign to a salesperson
        inquiry = inquiryRepo.save(inquiry);

        log.info("Public inquiry submitted: {} from {}", inquiry.getId(), customer.getPhone());
        return mapper.toResponse(inquiry);
    }

    @Override
    @Transactional(readOnly = true)
    public InquiryDtos.InquiryResponse getById(UUID id) {
        return mapper.toResponse(inquiryRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", id)));
    }

    @Override
    public InquiryDtos.InquiryResponse update(UUID id, InquiryDtos.UpdateInquiryRequest req, UserPrincipal actor) {
        Inquiry inquiry = inquiryRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", id));
        if (req.status() != null) inquiry.setStatus(req.status());
        if (req.outcomeNotes() != null) inquiry.setOutcomeNotes(req.outcomeNotes());
        if (req.followUpAt() != null) inquiry.setFollowUpAt(req.followUpAt());
        if (inquiry.getAcknowledgedAt() == null && req.status() == InquiryStatus.ACKNOWLEDGED) {
            inquiry.setAcknowledgedAt(Instant.now());
        }
        inquiry = inquiryRepo.save(inquiry);
        return mapper.toResponse(inquiry);
    }

    @Override
    public InquiryDtos.InquiryResponse assign(UUID id, InquiryDtos.AssignInquiryRequest req, UserPrincipal actor) {
        Inquiry inquiry = inquiryRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", id));
        inquiry.setAssignedTo(req.assignedTo());
        inquiry = inquiryRepo.save(inquiry);
        return mapper.toResponse(inquiry);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InquiryDtos.InquiryResponse> list(UUID assignedTo, InquiryStatus status, int page, int size) {
        Page<Inquiry> result = inquiryRepo.findByFilters(assignedTo,
                status != null ? status.name() : null, PageRequest.of(page, size));
        List<InquiryDtos.InquiryResponse> content = result.getContent().stream()
                .map(mapper::toResponse).toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<InquiryDtos.InquirySummary> getPendingFollowUps(UserPrincipal actor) {
        // TODO: Filter by assignedTo = actor (for salesperson) or all (for manager)
        return inquiryRepo.findPendingFollowUps().stream()
                .map(i -> new InquiryDtos.InquirySummary(i.getId(), null, null, i.getSubjectType(),
                        i.getStatus(), i.getCreatedAt(), i.getFollowUpAt()))
                .toList();
    }
}
