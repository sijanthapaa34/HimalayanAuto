package com.HimalayanAuto.CFMoto.serviceImpl;


import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Specification;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.inventory.MotorcycleEvent;
import com.HimalayanAuto.CFMoto.model.inventory.Reservation;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.SpecificationRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleEventRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.ReservationRepository;
import com.HimalayanAuto.CFMoto.service.*;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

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
    private final VariantService variantService;
    private final MotorcycleModelService modelService;
    private final SpecsService specsService;
    private final BrandService brandService;
    private final MotorcycleMapper mapper;

    @Override
    public MotorcycleDtos.MotorcycleResponse create(
            MotorcycleDtos.CreateMotorcycleRequest req,
            UserPrincipal actor
    ) {

        // =====================================================
        // 1. FIND OR CREATE BRAND
        // =====================================================

        Brand brand = brandService.findBySlug(req.brand().name())
                .orElseGet(() ->
                        brandService.createInternal(
                                req.brand().name(),
                                req.brand().logoUrl(),
                                req.brand().description(),
                                req.brand().displayOrder()
                        )
                );
        // =====================================================
        // 2. FIND OR CREATE MOTORCYCLE MODEL
        // =====================================================
        Optional<MotorcycleModel> existingModel =
                modelService.findBySlug(req.model().name());

        MotorcycleModel model;

        if (existingModel.isPresent()) {
            model = existingModel.get();
        } else {

            // Validate required fields for a NEW model
            if (req.model().modelYear() == null
                    || req.model().displacement() == null
                    || req.model().category() == null
                    || req.model().category().isBlank()) {

                throw new BusinessException(
                        "MODEL_DETAILS_REQUIRED",
                        "Model year, displacement and category are required when creating a new motorcycle model."
                );
            }

            model = modelService.createInternal(
                    brand,
                    req.model().name(),
                    req.model().modelYear(),
                    req.model().displacement(),
                    req.model().category(),
                    req.model().warranty(),
                    req.model().description(),
                    req.model().websiteDescription(),
                    null,
                    req.model().isActive(),
                    req.model().isPublished()
            );
        }

        // =====================================================
        // 3. VALIDATE MODEL-BRAND RELATIONSHIP
        // =====================================================

        if (!model.getBrand().getId().equals(brand.getId())) {
            throw new BusinessException(
                    "MOTORCYCLE_MODEL_BRAND_MISMATCH",
                    "This motorcycle model already belongs to another brand."
            );
        }

        // =====================================================
        // 4. FIND OR CREATE VARIANT
        // =====================================================

        Optional<Variant> existingVariant =
                variantService.findByModel_IdAndName(
                        model.getId(),
                        req.variant().name()
                );

        Variant variant;

        if (existingVariant.isPresent()) {
            variant = existingVariant.get();
        } else {

            // Validate required fields for a NEW variant
            if (req.variant().priceNpr() == null
                    || req.variant().priceNpr().compareTo(BigDecimal.ZERO) <= 0
                    || req.variant().color() == null
                    || req.variant().color().isBlank()) {

                throw new BusinessException(
                        "VARIANT_DETAILS_REQUIRED",
                        "A valid price is required when creating a new motorcycle variant."
                );
            }

            variant = variantService.createInternal(
                    model,
                    req.variant().name(),
                    req.variant().color(),
                    req.variant().colorHex(),
                    req.variant().priceNpr(),
                    req.variant().isPublished(),
                    req.variant().displayOrder()
            );
        }

        // =====================================================
        // 5. CREATE MISSING SPECIFICATIONS
        // =====================================================

        if (req.variant().specifications() != null && !req.variant().specifications().isEmpty()) {

            Set<String> requestSpecificationKeys = new HashSet<>();

            for (var specReq : req.variant().specifications()) {

                String key = specReq.key().trim().toLowerCase(Locale.ROOT);

                if (!requestSpecificationKeys.add(key)) {
                    throw new BusinessException(
                            "DUPLICATE_SPECIFICATION_KEY",
                            "Duplicate specification key: " + specReq.key()
                    );
                }

                // Skip specifications that already exist
                if (specsService.existsByVariant_IdAndKey(
                        variant.getId(),
                        key
                )) {
                    continue;
                }

                // Create missing specification
                specsService.createInternal(
                        variant,
                        key,
                        specReq.value(),
                        specReq.unit(),
                        specReq.group(),
                        specReq.displayOrder()
                );
            }
        }


        // =====================================================
        // 6. VALIDATE PHYSICAL MOTORCYCLE UNIQUENESS
        // =====================================================

        if (motorcycleRepo.existsByEngineNo(
                req.motorcycle().engineNo()
        )) {
            throw new BusinessException(
                    "DUPLICATE_ENGINE_NUMBER",
                    "A motorcycle with this engine number already exists."
            );
        }

        if (motorcycleRepo.existsByVin(
                req.motorcycle().vin()
        )) {
            throw new BusinessException(
                    "DUPLICATE_VIN",
                    "A motorcycle with this VIN already exists."
            );
        }


        // =====================================================
        // 7. REGISTER NEW PHYSICAL MOTORCYCLE
        // =====================================================

        Motorcycle motorcycle = new Motorcycle();

        motorcycle.setVariant(variant);
        motorcycle.setStockId(generateStockId());

        motorcycle.setEngineNo(req.motorcycle().engineNo());
        motorcycle.setVin(req.motorcycle().vin());
        motorcycle.setRegNo(req.motorcycle().regNo());

        motorcycle.setModelYear(req.motorcycle().modelYear());
        motorcycle.setPurchaseDate(req.motorcycle().purchaseDate());

        motorcycle.setCostPrice(req.motorcycle().costPrice());

        motorcycle.setSellingPrice(
                req.motorcycle().sellingPrice() != null
                        ? req.motorcycle().sellingPrice()
                        : variant.getPriceNpr()
        );

        motorcycle.setIsPricePublished(
                req.motorcycle().isPricePublished() == null || req.motorcycle().isPricePublished()
        );

        motorcycle.setNotes(req.motorcycle().notes());

        motorcycle.setStatus(MotorcycleStatus.ORDERED);

        motorcycle = motorcycleRepo.save(motorcycle);


        // =====================================================
        // 8. RECORD MOTORCYCLE EVENT
        // =====================================================

        emitEvent(motorcycle, MotorcycleStatus.ORDERED, actor, "Motorcycle registered in inventory");
        return mapper.toResponse(motorcycle);
    }

    @Transactional
    public Motorcycle registerFromPurchase(PurchaseOrderItem item,
                                           PurchasingDtos.RegisterBikeRequest req,
                                           UserPrincipal actor) {

        String vin = req.vin().trim().toUpperCase();
        String engineNo = req.engineNo().trim().toUpperCase();

        if (motorcycleRepo.existsByVin(vin))
            throw new BusinessException("DUPLICATE_CHASSIS_NO", "Chassis/VIN already registered: " + vin);
        if (motorcycleRepo.existsByEngineNo(engineNo))
            throw new BusinessException("DUPLICATE_ENGINE_NO", "Engine number already registered: " + engineNo);

        Motorcycle bike = new Motorcycle();
        bike.setPurchaseOrderItem(item);
        bike.setVariant(item.getVariant());
        bike.setStockId(generateStockId());
        bike.setVin(vin);
        bike.setEngineNo(engineNo);
        bike.setModelYear(req.modelYear());
        bike.setPurchaseDate(req.receivedDate() != null ? req.receivedDate() : LocalDate.now());
        bike.setCostPrice(item.getUnitCost());
        bike.setStatus(MotorcycleStatus.RECEIVED);
        bike.setNotes(req.notes());
        // sellingPrice left null until a manager sets it; regNo is set after transport office registration

        bike = motorcycleRepo.save(bike);

        // your docs say MotorcycleEvent is the authoritative lifecycle, so log the first event here.
        // Use whatever your updateStatus uses internally, e.g.:
        emitEvent(bike, MotorcycleStatus.ORDERED, actor, "Motorcycle registered in inventory");

        return bike;
    }

    @Override
    @Transactional(readOnly = true)
    public MotorcycleDtos.MotorcycleResponse getById(UUID id) {
        Motorcycle m = findById(id);
        return mapper.toResponse(m);
    }

    @Override
    public Motorcycle findById(UUID id) {
        return motorcycleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse update(UUID id, MotorcycleDtos.UpdateMotorcycleRequest req, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));

//        if (req.color() != null) m.setColor(req.color());
        if (req.regNo() != null) m.setRegNo(req.regNo());
        if (req.notes() != null) m.setNotes(req.notes());
        if (req.isPricePublished() != null) m.setIsPricePublished(req.isPricePublished());

        m = motorcycleRepo.save(m);
        return mapper.toResponse(m);
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse updateSellPrice(UUID id, MotorcycleDtos.UpdateSellPriceRequest req, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));

        // TODO: Validate new price >= purchase price (no below-cost selling) unless override
        m.setSellingPrice(req.sellPrice());
        m = motorcycleRepo.save(m);

        // TODO: Audit log entry with before/after + reason
        log.info("Sell price updated for {}: {} → {} by {} (reason: {})",
                m.getStockId(), m.getSellingPrice(), req.sellPrice(), actor.getUsername(), req.reason());

        return mapper.toResponse(m);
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
    public PagedResponse<MotorcycleDtos.MotorcycleListResponse> list(
            MotorcycleStatus status,
            UUID variantId,
            String brand,
            String search,
            boolean forJobCard,
            int page,
            int size
    ) {
        Page<Motorcycle> result = motorcycleRepo.findByFilters(
                status,
                variantId,
                brand != null && !brand.isBlank() ? brand.trim() : null,
                search != null && !search.isBlank() ? search.trim() : null,
                forJobCard,
                PageRequest.of(page, size)
        );

        List<MotorcycleDtos.MotorcycleListResponse> content = result.getContent()
                .stream()
                .map(mapper::toListResponse)
                .toList();

        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse updateStatus(UUID id, MotorcycleDtos.MotorcycleStatusUpdateRequest req, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));

        return transitionStatus(m, req.newStatus(), req.reason(), actor);
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse markSold(UUID id, String reason, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
        if (m.getStatus() != MotorcycleStatus.AVAILABLE && m.getStatus() != MotorcycleStatus.RESERVED) {
            throw new BusinessException("MOTORCYCLE_NOT_SELLABLE",
                    "Only available or reserved motorcycles can be sold (current status: " + m.getStatus() + ")");
        }
        return transitionStatus(m, MotorcycleStatus.SOLD, reason, actor, true);
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse reserve(UUID id, MotorcycleDtos.ReserveMotorcycleRequest req, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));

        if (m.getStatus() != MotorcycleStatus.AVAILABLE) {
            throw new BusinessException("NOT_AVAILABLE", "Motorcycle is not available for reservation (status: " + m.getStatus() + ")");
        }

        Reservation reservation = new Reservation();
        reservation.setMotorcycle(m);
        reservation.setCustomerId(req.customerId());
        reservation.setSalespersonId(req.salespersonId() != null ? req.salespersonId() : actor.getId());
        int holdHours = req.holdHours() != null ? req.holdHours() : 72;
        reservation.setExpiresAt(Instant.now().plusSeconds(holdHours * 3600L));
        reservation.setDepositAmount(req.depositAmount());
        reservation.setDepositMethod(req.depositMethod());
        reservation.setDepositReference(req.depositReference());
        reservation.setStatus("ACTIVE");
        reservationRepo.save(reservation);

        m.setStatus(MotorcycleStatus.RESERVED);
        m = motorcycleRepo.save(m);
        emitEvent(m, MotorcycleStatus.RESERVED, actor, "Reserved for customer " + req.customerId());

        return mapper.toResponse(m);
    }

    @Override
    public MotorcycleDtos.MotorcycleResponse releaseReservation(UUID id, String reason, UserPrincipal actor) {
        Motorcycle m = motorcycleRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));

        if (m.getStatus() != MotorcycleStatus.RESERVED) {
            throw new BusinessException("NOT_RESERVED", "Motorcycle is not currently reserved");
        }

        reservationRepo.findByMotorcycleIdAndStatus(id, "ACTIVE").ifPresent(r -> {
            r.setStatus("RELEASED");
            r.setReleasedAt(Instant.now());
            r.setReleasedReason(reason);
            reservationRepo.save(r);
        });

        m.setStatus(MotorcycleStatus.AVAILABLE);
        m = motorcycleRepo.save(m);
        emitEvent(m, MotorcycleStatus.AVAILABLE, actor, "Reservation released: " + reason);

        return mapper.toResponse(m);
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
    public MotorcycleDtos.StatisticsResponse getStatistics() {
        // Count all non-deleted motorcycles
        long totalUnits = motorcycleRepo.count();
        
        // Count by specific statuses
        long reserved = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RESERVED);
        long sold = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.SOLD);
        long delivered = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.DELIVERED);
        
        // Match dashboard inventory counts: physically present and not sold or damaged.
        long inStock = motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RECEIVED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.INSPECTED)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.AVAILABLE)
                + motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RETURNED);
        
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
        Map<MotorcycleStatus, Set<MotorcycleStatus>> transitions = new EnumMap<>(MotorcycleStatus.class);
        transitions.put(MotorcycleStatus.ORDERED, EnumSet.of(MotorcycleStatus.IN_TRANSIT));
        transitions.put(MotorcycleStatus.IN_TRANSIT, EnumSet.of(MotorcycleStatus.RECEIVED, MotorcycleStatus.DAMAGED));
        transitions.put(MotorcycleStatus.RECEIVED, EnumSet.of(MotorcycleStatus.INSPECTED, MotorcycleStatus.DAMAGED));
        transitions.put(MotorcycleStatus.INSPECTED, EnumSet.of(MotorcycleStatus.AVAILABLE, MotorcycleStatus.DAMAGED));
        transitions.put(MotorcycleStatus.AVAILABLE, EnumSet.of(
                MotorcycleStatus.DAMAGED,
                MotorcycleStatus.DISCONTINUED,
                MotorcycleStatus.WRITTEN_OFF));
        transitions.put(MotorcycleStatus.SOLD, EnumSet.of(MotorcycleStatus.DELIVERED));
        transitions.put(MotorcycleStatus.DAMAGED, EnumSet.of(MotorcycleStatus.INSPECTED, MotorcycleStatus.WRITTEN_OFF));
        transitions.put(MotorcycleStatus.RETURNED, EnumSet.of(MotorcycleStatus.INSPECTED));

        if (from == to) return;
        if (!transitions.getOrDefault(from, Set.of()).contains(to)) {
            throw new BusinessException("MOTORCYCLE_BAD_TRANSITION",
                    "Illegal motorcycle status transition " + from + " → " + to);
        }
    }

    private MotorcycleDtos.MotorcycleResponse transitionStatus(
            Motorcycle motorcycle,
            MotorcycleStatus newStatus,
            String reason,
            UserPrincipal actor) {
        return transitionStatus(motorcycle, newStatus, reason, actor, false);
    }

    private MotorcycleDtos.MotorcycleResponse transitionStatus(
            Motorcycle motorcycle,
            MotorcycleStatus newStatus,
            String reason,
            UserPrincipal actor,
            boolean saleTransition) {
        MotorcycleStatus previousStatus = motorcycle.getStatus();
        if (saleTransition) {
            if (newStatus != MotorcycleStatus.SOLD
                    || (previousStatus != MotorcycleStatus.AVAILABLE && previousStatus != MotorcycleStatus.RESERVED)) {
                throw new BusinessException("MOTORCYCLE_BAD_TRANSITION",
                        "A sale can only move an available or reserved motorcycle to SOLD");
            }
        } else {
            validateTransition(previousStatus, newStatus);
        }
        if (previousStatus == newStatus) return mapper.toResponse(motorcycle);

        motorcycle.setStatus(newStatus);
        motorcycle = motorcycleRepo.save(motorcycle);
        emitEvent(motorcycle, newStatus, actor, reason);
        log.info("Motorcycle {} status: {} → {} by {}",
                motorcycle.getStockId(), previousStatus, newStatus,
                actor == null ? "system" : actor.getUsername());
        return mapper.toResponse(motorcycle);
    }
}
