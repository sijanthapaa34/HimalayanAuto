package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.dto.workshop.WorkshopDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.ServiceMapper;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceType;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import com.HimalayanAuto.CFMoto.model.service.JobCardPart;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.repository.service.JobCardPartRepository;
import com.HimalayanAuto.CFMoto.repository.service.JobCardRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.HimalayanAuto.CFMoto.service.JobCardService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Job card flow, rewritten against the REAL JobCard entity.
 *
 * What changed vs the old implementation (and why):
 *  - JobCardLabour is gone: the entity has ONE labor line per card
 *    (laborDescription + laborCharge + timeSpentMinutes), so /labours now
 *    UPSERTS that line instead of appending rows to a phantom table.
 *  - create() actually persists a card (the old body was commented out and
 *    returned an unsaved entity), generates 'JC-<year>-####' numbers and
 *    fills the bike snapshot — from the tracked Motorcycle via
 *    variant→model→brand when motorcycleId is given, otherwise from the
 *    request (walk-in bikes must carry bikeBrand + bikeModel).
 *  - addPart() deducts stock for real through
 *    InventoryService.recordMovement(ISSUE), which also refuses to
 *    over-draw; the part line is stamped stockDeducted = true and warranty
 *    parts are excluded from partsTotal while still leaving the store.
 *  - advanceStatus() enforces the state machine documented on
 *    JobCardStatus instead of allowing any jump, and delivery requires the
 *    collected amount when the job total is above zero.
 *  - Totals follow the entity contract: partsTotal = SUM(billable part
 *    lineTotals), total = partsTotal + laborCharge. No discount/tax columns
 *    exist on the card, so finalize no longer pretends to apply them.
 *  - Invoice (Sale) generation stays deliberately deferred — see README.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class JobCardServiceImpl implements JobCardService {

    private final JobCardRepository jobCardRepo;
    private final JobCardPartRepository partRepo;
    private final InventoryItemRepository inventoryRepo;
    private final MotorcycleRepository motorcycleRepo;
    private final CustomerRepository customerRepo;
    private final UserRepository userRepo;
    private final ServiceMapper mapper;
    private final InventoryService inventoryService;

    // ---- state machine (mirrors the JobCardStatus javadoc) ----

    private static final Map<JobCardStatus, Set<JobCardStatus>> LEGAL_TRANSITIONS = buildTransitions();

    private static Map<JobCardStatus, Set<JobCardStatus>> buildTransitions() {
        Map<JobCardStatus, Set<JobCardStatus>> m =
                new EnumMap<JobCardStatus, Set<JobCardStatus>>(JobCardStatus.class);
        m.put(JobCardStatus.CREATED,
                EnumSet.of(JobCardStatus.DIAGNOSING, JobCardStatus.CANCELLED_BY_SHOWROOM));
        m.put(JobCardStatus.DIAGNOSING,
                EnumSet.of(JobCardStatus.AWAITING_APPROVAL,
                        JobCardStatus.CANCELLED_BY_CUSTOMER, JobCardStatus.CANCELLED_BY_SHOWROOM));
        m.put(JobCardStatus.AWAITING_APPROVAL,
                EnumSet.of(JobCardStatus.APPROVED,
                        JobCardStatus.CANCELLED_BY_CUSTOMER, JobCardStatus.CANCELLED_BY_SHOWROOM));
        m.put(JobCardStatus.APPROVED,
                EnumSet.of(JobCardStatus.IN_PROGRESS, JobCardStatus.CANCELLED_BY_SHOWROOM));
        m.put(JobCardStatus.IN_PROGRESS, EnumSet.of(JobCardStatus.QUALITY_CHECK));
        // QUALITY_CHECK fail → back to IN_PROGRESS for rework
        m.put(JobCardStatus.QUALITY_CHECK,
                EnumSet.of(JobCardStatus.READY_FOR_DELIVERY, JobCardStatus.IN_PROGRESS));
        m.put(JobCardStatus.READY_FOR_DELIVERY, EnumSet.of(JobCardStatus.DELIVERED));
        return m;
    }

    @Override
    public ServiceDtos.JobCardResponse create(ServiceDtos.CreateJobCardRequest req, UserPrincipal actor) {
        Customer customer = customerRepo.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", req.customerId()));

        JobCard jc = new JobCard();
        jc.setJobCardNo(nextJcNo());
        jc.setCustomerId(customer.getId());
        jc.setCustomerName(customer.getName());
        jc.setCustomerPhone(customer.getPhone());
        jc.setAppointmentId(req.appointmentId());
        jc.setServiceType(req.serviceType());
        jc.setOdometerKm(req.odometerKm());
        jc.setComplaints(req.complaints());
        jc.setNotes(req.notes());
        jc.setLaborDescription(req.laborDescription());
        jc.setLaborCharge(nz(req.laborCharge()));
        // warranty work is never billed, whichever way it was flagged
        jc.setWarrantyClaim(Boolean.TRUE.equals(req.warrantyClaim())
                || req.serviceType() == ServiceType.WARRANTY_SERVICE);

        if (req.motorcycleId() != null) {
            Motorcycle mc = motorcycleRepo.findById(req.motorcycleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", req.motorcycleId()));
            jc.setMotorcycleId(mc.getId());
            applySnapshotFromMotorcycle(jc, mc);
        } else {
            if (isBlank(req.bikeBrand()) || isBlank(req.bikeModel())) {
                throw new BusinessException("JOB_CARD_BIKE_REQUIRED",
                        "Walk-in job cards need bikeBrand and bikeModel (no motorcycleId given)");
            }
            jc.setBikeBrand(req.bikeBrand().trim());
            jc.setBikeModel(req.bikeModel().trim());
            jc.setBikeColor(req.bikeColor());
            jc.setBikeRegNo(req.bikeRegNo());
            jc.setBikeChassisNo(req.bikeChassisNo());
            jc.setBikeEngineNo(req.bikeEngineNo());
        }

        jc.setStatus(JobCardStatus.CREATED);
        if (actor != null) jc.setServiceAdvisorId(actor.getId());
//        if (req.technicianId() != null) assignTechnician(jc, req.technicianId());

        jc = jobCardRepo.save(jc);
        log.info("Job card {} created for customer {} by {}",
                jc.getJobCardNo(), customer.getName(), actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceDtos.JobCardResponse getById(UUID id) {
        return toResponse(jobCardRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id)));
    }

    @Override
    public ServiceDtos.JobCardResponse update(UUID id, ServiceDtos.UpdateJobCardRequest req, UserPrincipal actor) {
        JobCard jc = jobCardRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
        assertEditable(jc);

        if (req.technicianId() != null) assignTechnician(jc, req.technicianId());
        if (req.odometerKm() != null) jc.setOdometerKm(req.odometerKm());
        if (req.complaints() != null) jc.setComplaints(req.complaints());
        if (req.diagnosis() != null) jc.setDiagnosis(req.diagnosis());
        if (req.workPerformed() != null) jc.setWorkPerformed(req.workPerformed());
        if (req.laborDescription() != null) jc.setLaborDescription(req.laborDescription());
        if (req.timeSpentMinutes() != null) jc.setTimeSpentMinutes(req.timeSpentMinutes());
        if (req.notes() != null) jc.setNotes(req.notes());
        if (req.laborCharge() != null) {
            jc.setLaborCharge(req.laborCharge());
            recalculateTotals(jc);
        }

        jc = jobCardRepo.save(jc);
        log.info("Job card {} updated by {}", jc.getJobCardNo(), actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    public ServiceDtos.JobCardResponse advanceStatus(UUID id, ServiceDtos.AdvanceJobCardStatusRequest req, UserPrincipal actor) {
        JobCard jc = jobCardRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
        JobCardStatus from = jc.getStatus();
        JobCardStatus to = req.newStatus();

        Set<JobCardStatus> allowed = LEGAL_TRANSITIONS.get(from);
        if (allowed == null || !allowed.contains(to)) {
            throw new BusinessException("JOB_CARD_BAD_TRANSITION",
                    "Illegal job card transition " + from + " → " + to);
        }

        switch (to) {
            case DIAGNOSING:
                // assignment happens at DIAGNOSING per the entity contract
                if (jc.getTechnicianId() == null) {
                    throw new BusinessException("JOB_CARD_TECHNICIAN_REQUIRED",
                            "Assign a technician (PUT /api/job-cards/" + id + ") before moving to DIAGNOSING");
                }
                jc.setAssignedAt(Instant.now());
                break;
            case READY_FOR_DELIVERY:
                // finalize is the normal route here; a direct jump still stamps completion
                if (jc.getCompletedAt() == null) jc.setCompletedAt(Instant.now());
                break;
            case DELIVERED:
                BigDecimal total = nz(jc.getTotal());
                if (total.signum() > 0) {
                    if (req.collectedAmount() == null) {
                        throw new BusinessException("JOB_CARD_PAYMENT_REQUIRED",
                                "Collect " + total + " NPR (pass collectedAmount) before delivering job card "
                                        + jc.getJobCardNo());
                    }
                    jc.setPaidAmount(req.collectedAmount());
                }
                jc.setDeliveredAt(Instant.now());
                break;
            case CANCELLED_BY_CUSTOMER:
            case CANCELLED_BY_SHOWROOM:
                jc.setNotes(appendNote(jc.getNotes(),
                        "Cancelled (" + to + ")" + (isBlank(req.reason()) ? "" : ": " + req.reason())));
                break;
            default:
                break;
        }

        jc.setStatus(to);
        jc = jobCardRepo.save(jc);
        log.info("Job card {} status {} → {} by {}",
                jc.getJobCardNo(), from, to, actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    public ServiceDtos.JobCardResponse addPart(UUID id, ServiceDtos.AddJobCardPartRequest req, UserPrincipal actor) {
        JobCard jc = jobCardRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
        assertWorkOpen(jc);

        InventoryItem item = inventoryRepo.findById(req.inventoryItemId())
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", req.inventoryItemId()));

        boolean warranty = Boolean.TRUE.equals(req.isWarrantyPart());
        BigDecimal unitPrice = req.unitPrice() != null ? req.unitPrice()
                : (item.getSellingPrice() != null ? item.getSellingPrice() : BigDecimal.ZERO);

        JobCardPart part = new JobCardPart();
        part.setJobCard(jc);
        part.setInventoryItemId(item.getId());
        part.setDescription(item.getName());
        part.setPartNo(item.getSku()); // no manufacturer part-no column on InventoryItem; sku is the traceable code
        part.setQty(req.qty());
        part.setUnitPrice(unitPrice);
        part.setLineTotal(unitPrice.multiply(BigDecimal.valueOf(req.qty())));
        part.setIsWarrantyPart(warranty);
        part.setStockDeducted(true); // movement below is synchronous and transactional
        part.setAddedBy(actor == null ? null : actor.getId());
        partRepo.save(part);

        // real stock out: decrements qtyOnHand, appends StockMovement(ISSUE, -qty, ref=JOB_CARD),
        // and throws BusinessException on insufficient stock (rolls the part row back with it)
        inventoryService.recordMovement(new InventoryDtos.StockMovementRequest(
                item.getId(),
                StockMovementType.ISSUE,
                req.qty(),
                isBlank(req.reason()) ? "Job card " + jc.getJobCardNo() : req.reason(),
                null,
                jc.getId(),
                "JOB_CARD",
                jc.getJobCardNo()), actor);

        recalculateTotals(jc);
        jc = jobCardRepo.save(jc);
        log.info("Job card {} part {} x{} added by {}",
                jc.getJobCardNo(), item.getSku(), req.qty(), actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    public ServiceDtos.JobCardResponse addLabour(UUID id, ServiceDtos.AddJobCardLabourRequest req, UserPrincipal actor) {
        JobCard jc = jobCardRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
        assertWorkOpen(jc);

        boolean hourly = "HOURLY".equalsIgnoreCase(req.rateType() == null ? "FLAT" : req.rateType());
        if (hourly) {
            if (req.hoursSpent() == null) {
                throw new BusinessException("JOB_CARD_HOURS_REQUIRED",
                        "hoursSpent is required when rateType is HOURLY");
            }
            jc.setLaborCharge(req.rate().multiply(req.hoursSpent()));
            jc.setTimeSpentMinutes(req.hoursSpent()
                    .multiply(BigDecimal.valueOf(60))
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue());
        } else {
            jc.setLaborCharge(req.rate());
        }
        jc.setLaborDescription(req.operation());
        if (req.technicianId() != null) assignTechnician(jc, req.technicianId());
        if (!isBlank(req.notes())) jc.setNotes(appendNote(jc.getNotes(), req.notes()));

        recalculateTotals(jc);
        jc = jobCardRepo.save(jc);
        log.info("Job card {} labour '{}' set to {} NPR by {}",
                jc.getJobCardNo(), req.operation(), jc.getLaborCharge(),
                actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    public ServiceDtos.JobCardResponse finalize(UUID id, ServiceDtos.FinalizeJobCardRequest req, UserPrincipal actor) {
        JobCard jc = jobCardRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", id));
        if (jc.getStatus() != JobCardStatus.IN_PROGRESS && jc.getStatus() != JobCardStatus.QUALITY_CHECK) {
            throw new BusinessException("JOB_CARD_NOT_FINALIZABLE",
                    "Job card " + jc.getJobCardNo() + " is " + jc.getStatus()
                            + " — only IN_PROGRESS or QUALITY_CHECK cards can be finalized");
        }
        if (!isBlank(req.notes())) jc.setNotes(appendNote(jc.getNotes(), req.notes()));

        recalculateTotals(jc);
        jc.setCompletedAt(Instant.now());
        jc.setStatus(JobCardStatus.READY_FOR_DELIVERY);
        jc = jobCardRepo.save(jc);
        log.info("Job card {} finalized (total {} NPR) by {}",
                jc.getJobCardNo(), jc.getTotal(), actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ServiceDtos.JobCardResponse> list(UUID technicianId, UUID advisorId,
                                                           JobCardStatus status, int page, int size) {
        Specification<JobCard> spec =
                (Root<JobCard> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
                    List<Predicate> ps = new ArrayList<Predicate>();
                    ps.add(cb.isNull(root.get("deletedAt")));
                    if (technicianId != null) ps.add(cb.equal(root.get("technicianId"), technicianId));
                    if (advisorId != null) ps.add(cb.equal(root.get("serviceAdvisorId"), advisorId));
                    if (status != null) ps.add(cb.equal(root.get("status"), status));
                    return cb.and(ps.toArray(new Predicate[0]));
                };

        Page<JobCard> result = jobCardRepo.findAll(spec,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<ServiceDtos.JobCardResponse> content = new ArrayList<ServiceDtos.JobCardResponse>();
        for (JobCard jc : result.getContent()) {
            content.add(toResponse(jc));
        }
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    // ------------------------------------------------------------ helpers

    private ServiceDtos.JobCardResponse toResponse(JobCard jc) {
        List<ServiceDtos.JobCardPartResponse> parts = new ArrayList<ServiceDtos.JobCardPartResponse>();
        for (JobCardPart p : partRepo.findByJobCardId(jc.getId())) {
            parts.add(mapper.toJobCardPartResponse(p));
        }
        return mapper.toJobCardResponse(jc, parts);
    }

    private void assignTechnician(JobCard jc, UUID technicianId) {
        User tech = userRepo.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("User", technicianId));
        jc.setTechnicianId(tech.getId());
        jc.setTechnicianName(tech.getFullName());
        if (jc.getAssignedAt() == null) jc.setAssignedAt(Instant.now());
    }

    private void applySnapshotFromMotorcycle(JobCard jc, Motorcycle mc) {
        String brand = "CFMOTO";
        String model = "";
        if (mc.getVariant() != null && mc.getVariant().getModel() != null) {
            MotorcycleModel mm = mc.getVariant().getModel();
            model = mm.getName() == null ? "" : mm.getName();
            if (mm.getBrand() != null && mm.getBrand().getName() != null) {
                brand = mm.getBrand().getName();
            }
        }
        jc.setBikeBrand(brand);
        jc.setBikeModel(model);
        jc.setBikeColor(mc.getVariant() != null ? mc.getVariant().getColor() : null);
        jc.setBikeRegNo(mc.getRegNo());
        jc.setBikeChassisNo(mc.getVin());
        jc.setBikeEngineNo(mc.getEngineNo());
    }

    /** partsTotal = billable part lines; total = partsTotal + laborCharge (entity contract). */
    private void recalculateTotals(JobCard jc) {
        BigDecimal billable = BigDecimal.ZERO;
        for (JobCardPart p : partRepo.findByJobCardId(jc.getId())) {
            if (Boolean.TRUE.equals(p.getIsWarrantyPart()) || p.getLineTotal() == null) continue;
            billable = billable.add(p.getLineTotal());
        }
        jc.setPartsTotal(billable);
        jc.setTotal(billable.add(nz(jc.getLaborCharge())));
    }

    private void assertEditable(JobCard jc) {
        JobCardStatus s = jc.getStatus();
        if (s == JobCardStatus.DELIVERED
                || s == JobCardStatus.CANCELLED_BY_CUSTOMER
                || s == JobCardStatus.CANCELLED_BY_SHOWROOM) {
            throw new BusinessException("JOB_CARD_LOCKED",
                    "Job card " + jc.getJobCardNo() + " is " + s + " and can no longer be modified");
        }
    }

    private void assertWorkOpen(JobCard jc) {
        assertEditable(jc);
        if (jc.getStatus() == JobCardStatus.READY_FOR_DELIVERY) {
            throw new BusinessException("JOB_CARD_READY",
                    "Job card " + jc.getJobCardNo() + " is finalized — no further parts or labour");
        }
    }

    /** 'JC-2026-0042' — count-based sequence; the unique constraint on job_card_no is the safety net. */
    private String nextJcNo() {
        String prefix = "JC-" + LocalDate.now().getYear() + "-";
        long seq = jobCardRepo.countByJobCardNoStartingWith(prefix) + 1;
        return String.format("%s%04d", prefix, seq);
    }

    private String appendNote(String existing, String addition) {
        if (isBlank(existing)) return addition;
        return existing + "\n" + addition;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    @Override
    @Transactional(readOnly = true)
    public WorkshopDtos.StatisticsResponse getStatistics() {
        long totalJobCards = jobCardRepo.count();
        long inProgress    = jobCardRepo.countByStatus(JobCardStatus.IN_PROGRESS)
                           + jobCardRepo.countByStatus(JobCardStatus.DIAGNOSING)
                           + jobCardRepo.countByStatus(JobCardStatus.APPROVED)
                           + jobCardRepo.countByStatus(JobCardStatus.QUALITY_CHECK);
        long completed     = jobCardRepo.countByStatus(JobCardStatus.DELIVERED);
        long pending       = jobCardRepo.countByStatus(JobCardStatus.CREATED)
                           + jobCardRepo.countByStatus(JobCardStatus.AWAITING_APPROVAL)
                           + jobCardRepo.countByStatus(JobCardStatus.READY_FOR_DELIVERY);
        BigDecimal totalRevenue = jobCardRepo.findAll().stream()
                .filter(jc -> jc.getTotal() != null)
                .map(JobCard::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new WorkshopDtos.StatisticsResponse(totalJobCards, inProgress, completed, pending, totalRevenue);
    }
}
