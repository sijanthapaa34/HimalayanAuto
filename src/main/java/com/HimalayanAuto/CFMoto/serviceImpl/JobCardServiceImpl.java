//package com.HimalayanAuto.CFMoto.serviceImpl;
//
//import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
//import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
//import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
//import com.HimalayanAuto.CFMoto.mapper.ServiceMapper;
//import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
//import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
//import com.HimalayanAuto.CFMoto.model.service.JobCard;
//import com.HimalayanAuto.CFMoto.model.service.JobCardPart;
//import com.HimalayanAuto.CFMoto.repository.service.JobCardLabourRepository;
//import com.HimalayanAuto.CFMoto.repository.service.JobCardPartRepository;
//import com.HimalayanAuto.CFMoto.repository.service.JobCardRepository;
//import com.HimalayanAuto.CFMoto.service.InventoryService;
//import com.HimalayanAuto.CFMoto.service.JobCardService;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.time.Instant;
//import java.util.List;
//import java.util.UUID;
//
//@Slf4j
//@Service
//@RequiredArgsConstructor
//@Transactional
//public class JobCardServiceImpl implements JobCardService {
//
//    private final JobCardRepository jobCardRepo;
//    private final JobCardPartRepository partRepo;
//    private final JobCardLabourRepository labourRepo;
//    private final ServiceMapper mapper;
//    private final InventoryService inventoryService;
//
//    @Override
//    public ServiceDtos.JobCardResponse create(ServiceDtos.CreateJobCardRequest req, UserPrincipal actor) {
//        JobCard jc = new JobCard();
////        jc.setJcNo(generateJcNo());
////        jc.setAppointmentId(req.appointmentId());
////        jc.setCustomerId(req.customerId());
////        jc.setMotorcycleId(req.motorcycleId());
////        jc.setExternalBikeDetails(req.externalBikeDetails());
////        jc.setServiceAdvisorId(req.serviceAdvisorId());
////        jc.setTechnicianId(req.technicianId());
////        jc.setScheduledDelivery(req.scheduledDelivery());
////        jc.setComplaint(req.complaint());
////        jc.setIntakeMileageKm(req.intakeMileageKm());
////        jc.setIntakeFuelLevel(req.intakeFuelLevel());
////        jc.setIntakeAccessories(req.intakeAccessories());
////        jc.setNotes(req.notes());
////        jc.setStatus(JobCardStatus.CREATED);
////        jc.setCreatedAtTs(Instant.now());
////        jc = jobCardRepo.save(jc);
////        log.info("Job card created: {} by {}", jc.getJcNo(), actor.getEmail());
//        return mapper.toJobCardResponse(jc);
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public ServiceDtos.JobCardResponse getById(UUID id) {
//        return mapper.toJobCardResponse(jobCardRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id)));
//    }
//
//    @Override
//    public ServiceDtos.JobCardResponse update(UUID id, ServiceDtos.UpdateJobCardRequest req, UserPrincipal actor) {
//        JobCard jc = jobCardRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
//        if (req.technicianId() != null) jc.setTechnicianId(req.technicianId());
//        if (req.scheduledDelivery() != null) jc.setScheduledDelivery(req.scheduledDelivery());
//        if (req.diagnosis() != null) jc.setDiagnosis(req.diagnosis());
//        if (req.recommendedWork() != null) jc.setRecommendedWork(req.recommendedWork());
//        if (req.notes() != null) jc.setNotes(req.notes());
//        if (req.intakeMileageKm() != null) jc.setIntakeMileageKm(req.intakeMileageKm());
//        if (req.intakeFuelLevel() != null) jc.setIntakeFuelLevel(req.intakeFuelLevel());
//        if (req.intakeAccessories() != null) jc.setIntakeAccessories(req.intakeAccessories());
//        jc = jobCardRepo.save(jc);
//        return mapper.toJobCardResponse(jc);
//    }
//
//    @Override
//    public ServiceDtos.JobCardResponse advanceStatus(UUID id, ServiceDtos.AdvanceJobCardStatusRequest req, UserPrincipal actor) {
//        JobCard jc = jobCardRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
//        // TODO: Validate state machine transition
//        JobCardStatus old = jc.getStatus();
//        jc.setStatus(req.newStatus());
//        // Record timestamp for each stage
//        switch (req.newStatus()) {
//            case DIAGNOSING -> jc.setDiagnosingAt(Instant.now());
//            case AWAITING_APPROVAL -> jc.setAwaitingApprovalAt(Instant.now());
//            case APPROVED -> jc.setApprovedAt(Instant.now());
//            case IN_PROGRESS -> jc.setInProgressAt(Instant.now());
//            case QUALITY_CHECK -> jc.setQualityCheckAt(Instant.now());
//            case READY_FOR_DELIVERY -> jc.setReadyAt(Instant.now());
//            case DELIVERED -> jc.setDeliveredAt(Instant.now());
//            case CANCELLED_BY_CUSTOMER, CANCELLED_BY_SHOWROOM -> {
//                jc.setCancelledAt(Instant.now());
//                jc.setCancellationReason(req.reason());
//            }
//            default -> {}
//        }
//        jc = jobCardRepo.save(jc);
//        log.info("Job card {} status: {} → {} by {}", jc.getJcNo(), old, req.newStatus(), actor.getEmail());
//        return mapper.toJobCardResponse(jc);
//    }
//
//    @Override
//    public ServiceDtos.JobCardResponse addPart(UUID id, ServiceDtos.AddJobCardPartRequest req, UserPrincipal actor) {
//        JobCard jc = jobCardRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
//        // Auto stock deduction: record ISSUE movement
//        // TODO: Call inventoryService.recordMovement(ISSUE) — wire up properly
//        JobCardPart part = new JobCardPart();
//        part.setJobCard(jc);
//        part.setInventoryItemId(req.inventoryItemId());
//        // TODO: Load item to get description + unitPrice
//        part.setQty(req.qty());
//        part.setUnitPrice(req.unitPrice() != null ? req.unitPrice() : BigDecimal.ZERO);
//        part.setLineDiscount(req.lineDiscount() != null ? req.lineDiscount() : BigDecimal.ZERO);
//        part.setLineTotal(part.getUnitPrice().multiply(BigDecimal.valueOf(part.getQty())).subtract(part.getLineDiscount()));
//        part.setConsumedBy(actor.getId());
//        part.setConsumedAt(Instant.now());
//        partRepo.save(part);
//        // Recalculate parts total
//        recalculateTotals(jc);
//        jc = jobCardRepo.save(jc);
//        return mapper.toJobCardResponse(jc);
//    }
//
//    @Override
//    public ServiceDtos.JobCardResponse addLabour(UUID id, ServiceDtos.AddJobCardLabourRequest req, UserPrincipal actor) {
//        JobCard jc = jobCardRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
//        JobCardLabour labour = new JobCardLabour();
//        labour.setJobCard(jc);
//        labour.setOperation(req.operation());
//        labour.setServiceCode(req.serviceCode());
//        labour.setRateType(req.rateType() != null ? req.rateType() : "FLAT");
//        labour.setHoursSpent(req.hoursSpent());
//        labour.setRate(req.rate());
//        labour.setTechnicianId(req.technicianId());
//        labour.setNotes(req.notes());
//        // Calculate line total
//        if ("HOURLY".equals(labour.getRateType()) && labour.getHoursSpent() != null) {
//            labour.setLineTotal(labour.getRate().multiply(labour.getHoursSpent()));
//        } else {
//            labour.setLineTotal(labour.getRate());
//        }
//        labourRepo.save(labour);
//        recalculateTotals(jc);
//        jc = jobCardRepo.save(jc);
//        return mapper.toJobCardResponse(jc);
//    }
//
//    @Override
//    public ServiceDtos.JobCardResponse finalize(UUID id, ServiceDtos.FinalizeJobCardRequest req, UserPrincipal actor) {
//        JobCard jc = jobCardRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
//        if (req.discountAmount() != null) jc.setDiscountAmount(req.discountAmount());
//        if (req.taxAmount() != null) jc.setTaxAmount(req.taxAmount());
//        if (req.notes() != null) jc.setNotes(req.notes());
//        recalculateTotals(jc);
//        // TODO: Generate service Sale (invoice) and link via serviceSaleId
//        jc.setStatus(JobCardStatus.READY_FOR_DELIVERY);
//        jc.setReadyAt(Instant.now());
//        jc = jobCardRepo.save(jc);
//        log.info("Job card {} finalized by {}", jc.getJcNo(), actor.getUsername());
//        return mapper.toJobCardResponse(jc);
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public PagedResponse<ServiceDtos.JobCardResponse> list(UUID technicianId, UUID advisorId, JobCardStatus status, int page, int size) {
//        Page<JobCard> result = jobCardRepo.findByFilters(technicianId, advisorId,
//                status != null ? status.name() : null, PageRequest.of(page, size));
//        List<ServiceDtos.JobCardResponse> content = result.getContent().stream()
//                .map(mapper::toJobCardResponse).toList();
//        return PagedResponse.of(content, page, size, result.getTotalElements());
//    }
////
////    private void recalculateTotals(JobCard jc) {
////        List<JobCardPart> parts = partRepo.findByJobCardId(jc.getId());
////        List<JobCardLabour> labours = labourRepo.findByJobCardId(jc.getId());
////        BigDecimal partsTotal = parts.stream().map(JobCardPart::getLineTotal)
////                .reduce(BigDecimal.ZERO, BigDecimal::add);
////        BigDecimal labourTotal = labours.stream().map(JobCardLabour::getLineTotal)
////                .reduce(BigDecimal.ZERO, BigDecimal::add);
////        jc.setPartsTotal(partsTotal);
////        jc.setLabourTotal(labourTotal);
////        BigDecimal taxable = partsTotal.add(labourTotal).subtract(jc.getDiscountAmount());
////        BigDecimal tax = jc.getTaxAmount() != null ? jc.getTaxAmount() : taxable.multiply(new BigDecimal("0.13"));
////        jc.setTaxAmount(tax);
////        jc.setGrandTotal(taxable.add(tax));
////    }
//
//    private String generateJcNo() {
//        return "JC-" + java.time.LocalDate.now().getYear() + "-" + System.currentTimeMillis() % 100000;
//    }
//}
