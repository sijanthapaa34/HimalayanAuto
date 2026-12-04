package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.InventoryMapper;
import com.HimalayanAuto.CFMoto.mapper.SaleMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.AuditLog;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import com.HimalayanAuto.CFMoto.model.sales.SaleItem;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.identity.AuditLogRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.repository.sales.PaymentRepository;
import com.HimalayanAuto.CFMoto.repository.sales.SaleItemRepository;
import com.HimalayanAuto.CFMoto.repository.sales.SaleRepository;
import com.HimalayanAuto.CFMoto.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SaleServiceImpl implements SaleService {

    private final SaleRepository saleRepo;
    private final SaleItemRepository saleItemRepo;
    private final SaleMapper mapper;
    private final InventoryMapper itemMapper;
    private final InventoryService inventoryService;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PaymentService paymentService;
    private final MotorcycleService motorcycleService;

    @Override
    public SaleDtos.SaleResponse create(SaleDtos.CreateSaleRequest req, UserPrincipal actor) {
        Sale sale = new Sale();
        sale.setInvoiceNo(generateInvoiceNo());
        sale.setCustomerId(req.customerId());
        sale.setCustomerName(resolveNewCustomerName(req.customerId(), req.customerName()));
        sale.setSalespersonId(req.salespersonId() != null ? req.salespersonId() : actor.getId());
        if (userRepository.findById(sale.getSalespersonId())
                .filter(user -> user.getDeletedAt() == null && Boolean.TRUE.equals(user.getIsActive()))
                .isEmpty()) {
            throw new ResourceNotFoundException("Salesperson", sale.getSalespersonId());
        }
        sale.setDiscount(
                req.discount() != null
                        ? req.discount()
                        : BigDecimal.ZERO
        );
        sale.setNotes(req.notes());
        sale.setStatus(SaleStatus.DRAFT);
        sale = saleRepo.save(sale);

        // Add sale items
        for (SaleDtos.CreateSaleItemRequest itemReq : req.items()) {
            addItemInternal(sale, itemReq, actor);
        }

        recalculate(sale);
        sale = saleRepo.save(sale);
        return toSaleResponse(sale);
    }

    @Override
    public SaleDtos.PosCheckoutResponse checkout(SaleDtos.PosCheckoutRequest req, UserPrincipal actor) {
        SaleDtos.SaleResponse draft = create(
                new SaleDtos.CreateSaleRequest(
                        req.customerId(),
                        req.customerName(),
                        null,
                        BigDecimal.ZERO,
                        null,
                        req.items()
                ),
                actor
        );
        finalize(draft.id(), actor);

        SaleDtos.PaymentResponse payment = null;
        if (req.amountPaid().compareTo(BigDecimal.ZERO) > 0) {
            payment = paymentService.record(draft.id(), new SaleDtos.RecordPaymentRequest(
                    req.paymentMethod(), req.amountPaid(), null, null, null), actor);
        }

        Sale sale = saleRepo.findByIdAndDeletedAtIsNull(draft.id())
                .orElseThrow(() -> new ResourceNotFoundException("Sale", draft.id()));
        return new SaleDtos.PosCheckoutResponse(toSaleResponse(sale), payment);
    }

    @Override
    @Transactional(readOnly = true)
    public SaleDtos.SaleResponse getById(UUID id) {
        Sale sale = saleRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", id));
        return toSaleResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse addItem(UUID saleId, SaleDtos.AddSaleItemRequest req, UserPrincipal actor) {
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.DRAFT) {
            throw new BusinessException("SALE_NOT_DRAFT", "Cannot add items to a non-draft sale");
        }
        addItemInternal(sale, new SaleDtos.CreateSaleItemRequest(
                req.motorcycleId(), req.inventoryItemId(), req.description(), req.itemSku(),
                req.qty(), req.unitPrice(), req.lineDiscount()), actor);
        recalculate(sale);
        sale = saleRepo.save(sale);
        return toSaleResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse removeItem(UUID saleId, UUID itemId, UserPrincipal actor) {
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.DRAFT) {
            throw new BusinessException("SALE_NOT_DRAFT", "Cannot remove items from a non-draft sale");
        }
        SaleItem item = saleItemRepo.findById(itemId)
                .filter(existing -> existing.getSale().getId().equals(saleId))
                .orElseThrow(() -> new ResourceNotFoundException("Sale item", itemId));
        saleItemRepo.delete(item);
        recalculate(sale);
        sale = saleRepo.save(sale);
        return toSaleResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse finalize(UUID saleId, UserPrincipal actor) {
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.DRAFT) {
            throw new BusinessException("SALE_NOT_DRAFT", "Only draft sales can be invoiced");
        }
        List<SaleItem> items = saleItemRepo.findBySaleId(saleId);
        if (items.isEmpty()) throw new BusinessException("EMPTY_SALE", "Cannot finalize a sale with no items");

        // Auto stock deduction
        for (SaleItem item : items) {
            if (item.getMotorcycleId() != null) {
                motorcycleService.markSold(item.getMotorcycleId(),
                        "Sold via invoice " + sale.getInvoiceNo(), actor);
                log.info("Motorcycle {} sold via {}", item.getMotorcycleId(), sale.getInvoiceNo());
            }
            if (item.getInventoryItemId() != null) {
                // Accessory/part sale — record StockMovement(SALE)
                inventoryService.recordMovement(new InventoryDtos.StockMovementRequest(
                        item.getInventoryItemId(), StockMovementType.SALE, item.getQty(),
                        null, null, sale.getId(), "SALE", sale.getInvoiceNo()
                ), actor);
            }
        }

        sale.setStatus(SaleStatus.INVOICED);
        sale.setInvoicedAt(Instant.now());
        sale = saleRepo.save(sale);
        auditStatus(actor, "sale.status_changed", sale.getId(), SaleStatus.DRAFT, SaleStatus.INVOICED, null);
        // TODO: DailyActivityLog entry
        log.info("Sale finalized: {} by {}", sale.getInvoiceNo(), actor.getUsername());
        return toSaleResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse refund(UUID saleId, SaleDtos.RefundRequest req, UserPrincipal actor) {
        throw new BusinessException(
                "REFUND_WORKFLOW_UNAVAILABLE",
                "A sale cannot be marked refunded until a credit note and refund workflow is implemented"
        );
    }

    @Override
    public SaleDtos.SaleResponse changeStatus(
            UUID saleId,
            SaleDtos.ChangeSaleStatusRequest req,
            UserPrincipal actor
    ) {
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() == req.status()) {
            return toSaleResponse(sale);
        }
        if (req.status() == SaleStatus.INVOICED) {
            return finalize(saleId, actor);
        }
        if (req.status() == SaleStatus.CANCELLED) {
            return cancel(saleId, req.reason(), actor);
        }
        throw new BusinessException(
                "INVALID_SALE_STATUS_TRANSITION",
                "Paid and partial statuses are determined by cleared payments; refunds require a credit note workflow"
        );
    }

    @Override
    public SaleDtos.SaleResponse cancel(UUID saleId, String reason, UserPrincipal actor) {
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.DRAFT) {
            throw new BusinessException("CANNOT_CANCEL_INVOICED",
                    "Only draft sales can be cancelled; invoiced sales require a refund");
        }
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("CANCELLATION_REASON_REQUIRED", "A cancellation reason is required");
        }
        if (reason.length() > 200) {
            throw new BusinessException("CANCELLATION_REASON_TOO_LONG", "Cancellation reason cannot exceed 200 characters");
        }
        SaleStatus previousStatus = sale.getStatus();
        sale.setStatus(SaleStatus.CANCELLED);
        sale.setCancelledAt(Instant.now());
        sale.setCancellationReason(reason);
        sale = saleRepo.save(sale);
        auditStatus(actor, "sale.status_changed", sale.getId(), previousStatus, SaleStatus.CANCELLED, reason);
        return toSaleResponse(sale);
    }
    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SaleDtos.SaleSummary> list(
            SaleStatus status,
            PaymentStatus paymentStatus,
            InventoryItemType type,
            String search,
            Instant start,
            Instant end,
            int page,
            int size
    ) {
        Page<Sale> result = saleRepo.findByFilters(
                status,
                paymentStatus,
                type,
                search != null && !search.isBlank() ? search.trim() : null,
                start,
                end,
                PageRequest.of(page, size)
        );

        List<SaleDtos.SaleSummary> content = result.getContent().stream()
                .map(sale -> {
                    BigDecimal cleared = paymentRepository.sumClearedBySaleId(sale.getId());
                    return new SaleDtos.SaleSummary(
                        sale.getId(),
                        sale.getInvoiceNo(),
                        resolveCustomerName(sale),
                        resolveSalespersonName(sale.getSalespersonId()),
                        sale.getSubtotal(),
                        sale.getDiscount(),
                        sale.getGrandTotal(),
                        cleared,
                        sale.getGrandTotal().subtract(cleared),
                        financialStatus(sale, cleared),
                        sale.getInvoicedAt(),
                        sale.getCreatedAt()
                    );
                })
                .toList();

        return PagedResponse.of(
                content,
                page,
                size,
                result.getTotalElements()
        );
    }

    private void addItemInternal(Sale sale, SaleDtos.CreateSaleItemRequest req, UserPrincipal actor) {
        SaleItem item = new SaleItem();
        item.setSale(sale);
        item.setMotorcycleId(req.motorcycleId());
        item.setInventoryItemId(req.inventoryItemId());
        item.setDescription(req.description());
        item.setItemSku(req.itemSku());
        item.setQty(req.qty());
        item.setUnitPrice(req.unitPrice());
        item.setLineDiscount(req.lineDiscount() != null ? req.lineDiscount() : BigDecimal.ZERO);
        item.setLineTotal(req.unitPrice().multiply(BigDecimal.valueOf(req.qty())).subtract(item.getLineDiscount()));
        item.setAddedBy(actor.getId());
        saleItemRepo.save(item);
    }

    private void recalculate(Sale sale) {
        List<SaleItem> items = saleItemRepo.findBySaleId(sale.getId());
        BigDecimal subtotal = items.stream().map(SaleItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = sale.getDiscount() != null ? sale.getDiscount() : BigDecimal.ZERO;
        BigDecimal taxableAmount = subtotal.subtract(discount);
        if (taxableAmount.signum() < 0) {
            throw new BusinessException("DISCOUNT_EXCEEDS_SUBTOTAL", "Sale discount cannot exceed the subtotal");
        }
        BigDecimal vatAmount = taxableAmount.multiply(new BigDecimal("0.13"))
                .setScale(2, RoundingMode.HALF_UP);
        sale.setSubtotal(subtotal);
        sale.setTaxableAmount(taxableAmount);
        sale.setVatAmount(vatAmount);
        sale.setGrandTotal(taxableAmount.add(vatAmount));
    }

    private SaleDtos.SaleResponse toSaleResponse(Sale sale) {
        SaleDtos.SaleResponse response = mapper.toResponse(sale);
        List<SaleDtos.SaleItemResponse> items = saleItemRepo.findBySaleId(sale.getId()).stream()
                .map(mapper::toItemResponse)
                .toList();
        List<SaleDtos.PaymentResponse> payments = paymentRepository.findBySaleId(sale.getId()).stream()
                .map(mapper::toPaymentResponse)
                .toList();
        BigDecimal cleared = paymentRepository.sumClearedBySaleId(sale.getId());
        return new SaleDtos.SaleResponse(
                response.id(),
                response.invoiceNo(),
                response.customerId(),
                resolveCustomerName(sale),
                response.salespersonId(),
                resolveSalespersonName(sale.getSalespersonId()),
                response.subtotal(),
                response.discount(),
                response.taxableAmount(),
                response.vatAmount(),
                response.grandTotal(),
                financialStatus(sale, cleared),
                cleared,
                response.grandTotal().subtract(cleared),
                response.invoicedAt(),
                response.paidAt(),
                items,
                payments,
                response.createdAt()
        );
    }

    private String resolveNewCustomerName(UUID customerId, String suppliedName) {
        if (customerId == null) {
            return StringUtils.hasText(suppliedName) ? suppliedName.trim() : "Walk-in Customer";
        }
        Customer customer = customerRepository.findById(customerId)
                .filter(existing -> existing.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        return customer.getName();
    }

    private String resolveCustomerName(Sale sale) {
        if (StringUtils.hasText(sale.getCustomerName())) {
            return sale.getCustomerName();
        }
        if (sale.getCustomerId() == null) {
            return "Walk-in Customer";
        }
        return customerRepository.findById(sale.getCustomerId())
                .map(Customer::getName)
                .filter(StringUtils::hasText)
                .orElse("Customer");
    }

    private String resolveSalespersonName(UUID salespersonId) {
        if (salespersonId == null) {
            return null;
        }
        return userRepository.findById(salespersonId)
                .map(User::getFullName)
                .orElse(null);
    }

    private SaleStatus financialStatus(Sale sale, BigDecimal cleared) {
        if (sale.getStatus() == SaleStatus.DRAFT
                || sale.getStatus() == SaleStatus.CANCELLED
                || sale.getStatus() == SaleStatus.REFUNDED) {
            return sale.getStatus();
        }
        if (cleared.compareTo(sale.getGrandTotal()) >= 0) {
            return SaleStatus.PAID;
        }
        return cleared.signum() > 0 ? SaleStatus.PARTIAL : SaleStatus.INVOICED;
    }

    private void auditStatus(
            UserPrincipal actor,
            String action,
            UUID entityId,
            SaleStatus before,
            SaleStatus after,
            String reason
    ) {
        AuditLog logEntry = new AuditLog();
        logEntry.setUserId(actor.getId());
        logEntry.setAction(action);
        logEntry.setEntityType("Sale");
        logEntry.setEntityId(entityId);
        logEntry.setDiff("{\"before\":\"" + before.name() + "\",\"after\":\"" + after.name() + "\"}");
        logEntry.setReason(reason);
        auditLogRepository.save(logEntry);
    }

    private String generateInvoiceNo() {
        return "CFM-PKH-" + java.time.LocalDate.now().getYear() + "-" + System.currentTimeMillis() % 100000;
    }

    @Override
    @Transactional(readOnly = true)
    public SaleDtos.StatisticsResponse getStatistics() {
        List<Sale> activeSales = saleRepo.findAll().stream()
                .filter(sale -> sale.getDeletedAt() == null)
                .toList();
        long totalSales = activeSales.size();
        long pending = 0;
        long completed = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal pendingPayments = BigDecimal.ZERO;
        for (Sale sale : activeSales) {
            BigDecimal cleared = paymentRepository.sumClearedBySaleId(sale.getId());
            SaleStatus status = financialStatus(sale, cleared);
            if (status == SaleStatus.DRAFT || status == SaleStatus.INVOICED || status == SaleStatus.PARTIAL) {
                pending++;
            }
            if (status == SaleStatus.PAID) {
                completed++;
                revenue = revenue.add(sale.getGrandTotal());
            }
            if (status == SaleStatus.INVOICED || status == SaleStatus.PARTIAL) {
                pendingPayments = pendingPayments.add(sale.getGrandTotal().subtract(cleared).max(BigDecimal.ZERO));
            }
        }
        return new SaleDtos.StatisticsResponse(totalSales, pending, completed, revenue, pendingPayments);
    }
}
