package com.HimalayanAuto.CFMoto.serviceImpl;


import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.exception.ActorNotFoundException;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.RoleSlug;
import com.HimalayanAuto.CFMoto.model.identity.Role;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.inventory.MotorcycleEvent;
import com.HimalayanAuto.CFMoto.model.inventory.Reservation;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.SpecificationRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleEventRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.ReservationRepository;
import com.HimalayanAuto.CFMoto.service.MotorcycleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Motorcycle service implementation.
 *
 * Handles motorcycle unit CRUD, lifecycle transitions, reservations, and
 * public catalog queries (model pages).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MotorcycleServiceImpl implements MotorcycleService {

    private final MotorcycleRepository motorcycleRepo;
    private final MotorcycleEventRepository eventRepo;
    private final ReservationRepository reservationRepo;
    private final VariantRepository variantRepo;
    private final MotorcycleModelRepository modelRepo;
    private final SpecificationRepository specRepo;
    private final MotorcycleMapper mapper;
    private final BrandRepository brandRepository;
    private final Helper helper;
    private final UserRepository userRepository;
    private final MotorcycleMapper motorcycleMapper;
    private final BrandServiceImpl brandServiceImpl;

    @Transactional
    public MotorcycleDtos.MotorcycleResponse create(MotorcycleDtos.CreateMotorcycleRequest req, UserPrincipal actor) {
        User user = userRepository.findById(actor.getId())
                .filter(u -> u.getDeletedAt() == null && Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> new ActorNotFoundException("Acting user not found or inactive"));
        if(!user.hasRole(RoleSlug.ADMIN)){
            throw new BusinessException("ACTION_NOT_ALLOWED", "Actor does not have required role: " + actor.getId());
        }

        Brand brand = resolveBrand(req.brandName());

        if (req.vin() != null && motorcycleRepo.existsByVin(req.vin())) {
            throw new BusinessException("DUPLICATE_VIN", "VIN already exists: " + req.vin());
        }

        MotorcycleModel m = new MotorcycleModel();
        m.setBrand(brand);
        m.setName(req.name());
        m.setSlug(helper.convertToSlug(req.name()));
        m.setModelYear(req.modelYear());
        m.setDisplacementCc(req.displacementCc());
        m.setCategory(req.category());
        m.setStatus(req.status());
        m.setVin(req.vin());
        m.setEngineNumber(req.engineNumber());
        m.setRegNumber(req.regNumber());
        m.setCostPrice(req.costPrice());
        m.setSellingPrice(req.sellingPrice());
        m.setDiscount(req.discount());
        m.setWarranty(req.warranty());
        m.setPurchaseDate(req.purchaseDate());
        m.setDescription(req.description());
        m.setHeroImageUrl(req.heroImageUrl());
        m.setWebsiteDescription(req.websiteDescription());
        m.setWebsiteDiscountPercent(req.websiteDiscountPercent());

        return motorcycleMapper.toResponse(modelRepo.save(m));
    }

    private Brand resolveBrand(String brandName) {
        String brandSlug = helper.convertToSlug(brandName);

        return brandRepository.findBySlugAndDeletedAtIsNull(brandSlug)
                .orElseGet(() -> brandServiceImpl.createInternal(brandName));
    }

    private void validate(MotorcycleDtos.CreateMotorcycleRequest req) {
//        if (req.discount() != null && req.discount().compareTo(req.sellingPrice()) > 0) {
//            throw new BusinessException("INVALID_DISCOUNT", "Discount cannot exceed selling price");
//        }
//        if (Boolean.TRUE.equals(req.publishToWebsite())) {
//            boolean noImages = req.websiteImages() == null || req.websiteImages().isEmpty();
//            boolean noDesc = req.websiteDescription() == null || req.websiteDescription().isBlank();
//            if (noImages || noDesc) {
//                throw new BusinessException("INVALID_WEBSITE_LISTING",
//                        "Website listing needs at least one image and a description");
//            }
//        }
    }

    @Override
    @Transactional(readOnly = true)
    public MotorcycleDtos.MotorcycleResponse getById(UUID id) {
//        Motorcycle m = motorcycleRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
//        return mapper.toResponse(m);
        return null;
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse update(UUID id, MotorcycleDtos.UpdateMotorcycleRequest req, UserPrincipal actor) {
//        Motorcycle m = motorcycleRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
//
//        if (req.color() != null) m.setColor(req.color());
//        if (req.regNo() != null) m.setRegNo(req.regNo());
//        if (req.location() != null) m.setLocation(req.location());
//        if (req.notes() != null) m.setNotes(req.notes());
//        if (req.isPricePublished() != null) m.setIsPricePublished(req.isPricePublished());
//
//        m = motorcycleRepo.save(m);
//        return mapper.toResponse(m);
        return null;
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse updateSellPrice(UUID id, MotorcycleDtos.UpdateSellPriceRequest req, UserPrincipal actor) {
//        Motorcycle m = motorcycleRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
//
//        // TODO: Validate new price >= purchase price (no below-cost selling) unless override
//        m.setSellPrice(req.sellPrice());
//        m = motorcycleRepo.save(m);
//
//        // TODO: Audit log entry with before/after + reason
//        log.info("Sell price updated for {}: {} → {} by {} (reason: {})",
//                m.getStockId(), m.getSellPrice(), req.sellPrice(), actor.getUsername(), req.reason());
//
//        return mapper.toResponse(m);
        return null;
    }

    @Override
    public void delete(UUID id, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));

        // Cannot delete sold/delivered motorcycles
        if (m.getStatus() == MotorcycleStatus.SOLD || m.getStatus() == MotorcycleStatus.DELIVERED) {
            throw new BusinessException("CANNOT_DELETE_SOLD", "Cannot delete a sold or delivered motorcycle");
        }

        m.setDeletedAt(Instant.now());
        motorcycleRepo.save(m);
        log.info("Motorcycle soft-deleted: {} by {}", m.getStockId(), actor.getUsername());
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<MotorcycleDtos.MotorcycleResponse> list(MotorcycleStatus status, UUID variantId, int page, int size) {
//        Page<Motorcycle> result = motorcycleRepo.findByFilters(
//                status != null ? status.name() : null,
//                variantId,
//                PageRequest.of(page, size)
//        );
//        List<MotorcycleDtos.MotorcycleResponse> content = result.getContent().stream()
//                .map(mapper::toResponse)
//                .toList();
//        return PagedResponse.of(content, page, size, result.getTotalElements());
        return null;
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse updateStatus(UUID id, MotorcycleDtos.MotorcycleStatusUpdateRequest req, UserPrincipal actor) {
//        Motorcycle m = motorcycleRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
//
//        // Validate transition (e.g., cannot go from DELIVERED back to AVAILABLE)
//        validateTransition(m.getStatus(), req.newStatus());
//
//        MotorcycleStatus oldStatus = m.getStatus();
//        m.setStatus(req.newStatus());
//        m = motorcycleRepo.save(m);
//
//        emitEvent(m, req.newStatus(), actor, req.reason());
//        log.info("Motorcycle {} status: {} → {} by {}", m.getStockId(), oldStatus, req.newStatus(), actor.getUsername());
//
//        return mapper.toResponse(m);
        return null;
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse reserve(UUID id, MotorcycleDtos.ReserveMotorcycleRequest req, UserPrincipal actor) {
//        Motorcycle m = motorcycleRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
//
//        if (m.getStatus() != MotorcycleStatus.AVAILABLE) {
//            throw new BusinessException("NOT_AVAILABLE", "Motorcycle is not available for reservation (status: " + m.getStatus() + ")");
//        }
//
//        Reservation reservation = new Reservation();
//        reservation.setMotorcycle(m);
//        reservation.setCustomerId(req.customerId());
//        reservation.setSalespersonId(req.salespersonId() != null ? req.salespersonId() : actor.getId());
//        int holdHours = req.holdHours() != null ? req.holdHours() : 72;
//        reservation.setExpiresAt(Instant.now().plusSeconds(holdHours * 3600L));
//        reservation.setDepositAmount(req.depositAmount());
//        reservation.setDepositMethod(req.depositMethod());
//        reservation.setDepositReference(req.depositReference());
//        reservation.setStatus("ACTIVE");
//        reservationRepo.save(reservation);
//
//        m.setStatus(MotorcycleStatus.RESERVED);
//        m = motorcycleRepo.save(m);
//        emitEvent(m, MotorcycleStatus.RESERVED, actor, "Reserved for customer " + req.customerId());
//
//        return mapper.toResponse(m);
        return null;
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse releaseReservation(UUID id, String reason, UserPrincipal actor) {
//        Motorcycle m = motorcycleRepo.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
//
//        if (m.getStatus() != MotorcycleStatus.RESERVED) {
//            throw new BusinessException("NOT_RESERVED", "Motorcycle is not currently reserved");
//        }
//
//        reservationRepo.findByMotorcycleIdAndStatus(id, "ACTIVE").ifPresent(r -> {
//            r.setStatus("RELEASED");
//            r.setReleasedAt(Instant.now());
//            r.setReleasedReason(reason);
//            reservationRepo.save(r);
//        });
//
//        m.setStatus(MotorcycleStatus.AVAILABLE);
//        m = motorcycleRepo.save(m);
//        emitEvent(m, MotorcycleStatus.AVAILABLE, actor, "Reservation released: " + reason);
//
//        return mapper.toResponse(m);
        return null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MotorcycleDtos.PublicMotorcycleResponse> listPublic() {
        return motorcycleRepo.findAvailablePublic().stream()
                .map(mapper::toPublicResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MotorcycleDtos.ModelDetailResponse getModelBySlug(String slug) {
        MotorcycleModel model = modelRepo.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("MotorcycleModel", "slug", slug));

        MotorcycleDtos.ModelDetailResponse detail = mapper.toModelDetail(model);
        // TODO: Load variants + specifications
        return detail;
    }

    @Override
    @Transactional(readOnly = true)
    public MotorcycleDtos.StatisticsResponse getStatistics() {
        // Count all non-deleted motorcycles
        long totalUnits = motorcycleRepo.count();
        
        // Count by specific statuses
        long reserved = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RESERVED);
        long sold = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.SOLD);
        long delivered = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.DELIVERED);
        
        // InStock = all statuses that represent available inventory
        // (PURCHASED, RECEIVED, INSPECTED, AVAILABLE, DAMAGED, RETURNED, DISCONTINUED)
        long inStock = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.PURCHASED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RECEIVED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.INSPECTED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.AVAILABLE)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.DAMAGED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RETURNED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.DISCONTINUED);
        
        return new MotorcycleDtos.StatisticsResponse(totalUnits, inStock, reserved, sold, delivered);
    }

    private String generateStockId() {
        int year = java.time.LocalDate.now().getYear();
        // TODO: Use a sequence/counter for the numeric part
        return "CFM-PKH-" + year + "-" + System.currentTimeMillis() % 100000;
    }

    private void emitEvent(Motorcycle motorcycle, MotorcycleStatus eventType, UserPrincipal actor, String reason) {
        MotorcycleEvent event = new MotorcycleEvent();
        event.setMotorcycle(motorcycle);
        event.setEventType(eventType);
        event.setToStatus(eventType);
        event.setOccurredAt(Instant.now());
        event.setUserId(actor != null ? actor.getId() : null);
        event.setReason(reason);
        eventRepo.save(event);
    }

    private void validateTransition(MotorcycleStatus from, MotorcycleStatus to) {
        // TODO: Implement state machine validation
        // Financial states (SOLD, DELIVERED, WRITTEN_OFF) are irreversible
        if (from == MotorcycleStatus.DELIVERED || from == MotorcycleStatus.WRITTEN_OFF) {
            throw new BusinessException("IRREVERSIBLE_STATE", "Cannot transition from " + from + " — terminal state");
        }
    }
}
