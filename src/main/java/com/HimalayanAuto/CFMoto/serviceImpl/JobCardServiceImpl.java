package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.Specification.JobCardSpecs;
import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.ServiceMapper;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import com.HimalayanAuto.CFMoto.model.service.*;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.StockMovementRepository;
import com.HimalayanAuto.CFMoto.repository.service.JobCardPartRepository;
import com.HimalayanAuto.CFMoto.repository.service.JobCardRepository;
import com.HimalayanAuto.CFMoto.repository.service.TechnicianRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.HimalayanAuto.CFMoto.service.JobCardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.springframework.data.jpa.domain.AbstractPersistable_.id;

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
    private final ServiceMapper mapper;
    private final InventoryService inventoryService;
    private final TechnicianRepository technicianRepo;
    private final StockMovementRepository stockMovementRepo;
    private final Helper helper;
    private final UserRepository userRepo;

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
                EnumSet.of(JobCardStatus.IN_PROGRESS));
        m.put(JobCardStatus.READY_FOR_DELIVERY, EnumSet.of(JobCardStatus.DELIVERED));
        return m;
    }

    @Transactional
    public ServiceDtos.JobCardResponse create(ServiceDtos.CreateJobCardRequest req, UserPrincipal currentUser) {
        Customer customer = customerRepo.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found", id));

        User actor = userRepo.findById(currentUser.getId()).orElseThrow(() -> new ResourceNotFoundException("Actor not found", currentUser.getId()));
        JobCard job = new JobCard();
        job.setCustomer(customer);
        job.setServiceAdvisor(actor);           // from the logged-in staff user
        job.setServiceType(req.serviceType());
        job.setOdometerKm(req.odometerKm());
        job.setStatus(JobCardStatus.CREATED);

        // ---- Bike: registered unit OR walk-in details; snapshot is always filled ----
        if (req.motorcycleId() != null) {
            Motorcycle bike = motorcycleRepo.findById(req.motorcycleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Motorcycle not found", req.motorcycleId()));
            job.setMotorcycle(bike);
            job.setBikeDetails(snapshotOf(bike));
        } else {
            job.setBikeDetails(snapshotOf(req.bikeDetails()));
        }

        if (req.technicianId() != null) {
            assignTechnician(job, req.technicianId());
        }

        // ---- Simple fields with defaults ----
        job.setComplaints(req.complaints() != null ? req.complaints() : new ArrayList<>());
        job.setWarrantyClaim(Boolean.TRUE.equals(req.warrantyClaim()));
        job.setLaborDescription(req.laborDescription());
        job.setLaborCharge(req.laborCharge() != null ? req.laborCharge() : BigDecimal.ZERO);
        job.setInternalNotes(req.internalNotes());

        // ---- Totals: no parts yet, so total = labor ----
        job.setPartsTotal(BigDecimal.ZERO);
        job.setTotal(job.getLaborCharge());
        job.setPaidAmount(BigDecimal.ZERO);

        String jobCardNo=helper.generateJobCardNo();
        while(jobCardRepo.existsByJobCardNo(jobCardNo)){
            jobCardNo=helper.generateJobCardNo();
        }
        job.setJobCardNo(jobCardNo);

        return toResponse(jobCardRepo.save(job));
    }

    @Override
    public List<ServiceDtos.JobCardSummaryResponse> recent() {
        return jobCardRepo.findRecent().stream()
                .map(mapper::toSummary)
                .toList();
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
        if(req.serviceType()!=null) jc.setServiceType(req.serviceType());
        if (req.warrantyClaim() != null) {jc.setWarrantyClaim(req.warrantyClaim());}
        if (req.odometerKm() != null) jc.setOdometerKm(req.odometerKm());
        if (req.complaints() != null) jc.setComplaints(List.of(req.complaints()));
        if (req.diagnosis() != null) jc.setDiagnosis(req.diagnosis());
        if (req.laborDescription() != null) jc.setLaborDescription(req.laborDescription());
        if (req.timeSpentMinutes() != null) jc.setTimeSpentMinutes(req.timeSpentMinutes());
        if (req.internalNotes() != null) jc.setInternalNotes(req.internalNotes());
        if (req.laborCharge() != null) {
            jc.setLaborCharge(req.laborCharge());
            recalculateTotals(jc);
        }

        jc = jobCardRepo.save(jc);
        log.info("Job card {} updated by {}", jc.getJobCardNo(), actor == null ? "system" : actor.getUsername());
        return toResponse(jc);
    }

    @Override
    public ServiceDtos.JobCardResponse advanceStatus(
            UUID id,
            ServiceDtos.AdvanceJobCardStatusRequest req,
            UserPrincipal actor) {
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
                if (jc.getTechnician() == null) {
                    throw new BusinessException("JOB_CARD_TECHNICIAN_REQUIRED",
                            "Assign a technician before moving the job card to DIAGNOSING");
                }
                jc.setAssignedAt(Instant.now());
                break;
            case DELIVERED:
                BigDecimal total = nz(jc.getTotal());
                BigDecimal paid = nz(jc.getPaidAmount());
                BigDecimal balance = total.subtract(paid);
                if (balance.signum() > 0) {
                    BigDecimal collected = req.collectedAmount();
                    if (collected == null || collected.signum() <= 0) {
                        throw new BusinessException("JOB_CARD_PAYMENT_REQUIRED",
                                "Enter the amount collected before delivering this job card");
                    }
                    if (collected.compareTo(balance) > 0) {
                        throw new BusinessException("JOB_CARD_OVERPAYMENT",
                                "Collected amount exceeds the remaining job card balance");
                    }
                    jc.setPaidAmount(paid.add(collected));
                } else if (req.collectedAmount() != null && req.collectedAmount().signum() > 0) {
                    throw new BusinessException("JOB_CARD_OVERPAYMENT",
                            "A zero-balance job card cannot record a payment");
                }
                jc.setDeliveredAt(Instant.now());
                break;
            case CANCELLED_BY_CUSTOMER:
            case CANCELLED_BY_SHOWROOM:
                restockJobCardParts(jc, actor);
                jc.setInternalNotes(appendNote(jc.getInternalNotes(),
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

    private void restockJobCardParts(JobCard jc, UserPrincipal actor) {

        List<StockMovement> issuedMovements =
                stockMovementRepo.findByRefTypeAndRefIdAndMovementType(
                        "JOB_CARD",
                        jc.getId(),
                        StockMovementType.ISSUE
                );

        for (StockMovement movement : issuedMovements) {

            // ISSUE movements must have a negative quantity.
            if (movement.getQtyDelta() >= 0) {
                continue;
            }

            int returnQty = Math.negateExact(movement.getQtyDelta());

            inventoryService.recordMovement(
                    new InventoryDtos.StockMovementRequest(
                            movement.getItem().getId(),
                            StockMovementType.RETURN,
                            returnQty,
                            "Returned due to job card cancellation: "
                                    + jc.getJobCardNo(),
                            null,
                            jc.getId(),
                            "JOB_CARD",
                            jc.getJobCardNo()
                    ),
                    actor
            );

            log.info(
                    "Restocked {} units of {} for cancelled job card {}",
                    returnQty,
                    movement.getItem().getSku(),
                    jc.getJobCardNo()
            );
        }
    }

    @Override
    @Transactional
    public ServiceDtos.JobCardResponse addPart(UUID jobCardId, ServiceDtos.AddJobCardPartRequest req, UserPrincipal actor) {
        JobCard jc = jobCardRepo.findById(jobCardId)
                .orElseThrow(() -> new ResourceNotFoundException("JobCard", jobCardId));
        assertWorkOpen(jc);

        InventoryItem item = inventoryRepo.findById(req.inventoryItemId())
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", req.inventoryItemId()));

        boolean warranty = Boolean.TRUE.equals(req.isWarrantyPart());
        BigDecimal unitPrice = req.unitPrice() != null ? req.unitPrice()
                : (item.getSellingPrice() != null ? item.getSellingPrice() : BigDecimal.ZERO);

        JobCardPart part = new JobCardPart();
        part.setJobCard(jc);
        part.setInventoryItem(item);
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
//        if (!isBlank(req.notes())) jc.setNotes(appendNote(jc.getNotes(), req.notes()));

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
    public Page<ServiceDtos.JobCardSummaryResponse> list
            (ServiceDtos.JobCardSearchCriteria jobCardSearchCriteria, Pageable pageable) {
        return jobCardRepo.findAll(JobCardSpecs.from(jobCardSearchCriteria), pageable)
                .map(mapper::toSummary);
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
        Technician tech = technicianRepo.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("Technician", technicianId));
        jc.setTechnician(tech);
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
//        jc.setBikeBrand(brand);
//        jc.setBikeModel(model);
//        jc.setBikeColor(mc.getVariant() != null ? mc.getVariant().getColor() : null);
//        jc.setBikeRegNo(mc.getRegNo());
//        jc.setBikeChassisNo(mc.getVin());
//        jc.setBikeEngineNo(mc.getEngineNo());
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



    // ---------- snapshot helpers ----------

    private BikeSnapshot snapshotOf(Motorcycle m) {
        BikeSnapshot bikeSnapshot=new BikeSnapshot();
        bikeSnapshot.setBrand(m.getVariant().getModel().getBrand().getName());
        bikeSnapshot.setColor(m.getVariant().getColor());
        bikeSnapshot.setRegNo(m.getRegNo());
        bikeSnapshot.setEngineNo(m.getEngineNo());
        bikeSnapshot.setModel(m.getVariant().getModel().getName());
        return bikeSnapshot;
    }

    private BikeSnapshot snapshotOf(ServiceDtos.CreateJobCardRequest.BikeDetails b) {
        BikeSnapshot bikeSnapshot=new BikeSnapshot();
        bikeSnapshot.setBrand(b.brand());
        bikeSnapshot.setColor(b.color());
        bikeSnapshot.setRegNo(b.regNo());
        bikeSnapshot.setEngineNo(b.engineNo());
        bikeSnapshot.setModel(b.model());
        return bikeSnapshot;
    }
}