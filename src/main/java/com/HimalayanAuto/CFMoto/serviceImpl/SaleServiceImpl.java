package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.SaleMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import com.HimalayanAuto.CFMoto.model.sales.SaleItem;
import com.HimalayanAuto.CFMoto.repository.sales.SaleItemRepository;
import com.HimalayanAuto.CFMoto.repository.sales.SaleRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.HimalayanAuto.CFMoto.service.PaymentService;
import com.HimalayanAuto.CFMoto.service.SaleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    // TODO: Inject MotorcycleService for markSold()

    @Override
    public SaleDtos.SaleResponse create(SaleDtos.CreateSaleRequest req, UserPrincipal actor) {
        Sale sale = new Sale();
        sale.setInvoiceNo(generateInvoiceNo());
        sale.setCustomerId(req.customerId());
        sale.setSalespersonId(req.salespersonId() != null ? req.salespersonId() : actor.getId());
        sale.setDiscount(req.discount() != null ? req.discount() : BigDecimal.ZERO);
        sale.setNotes(req.notes());
        sale.setStatus(SaleStatus.DRAFT);
        sale = saleRepo.save(sale);

        // Add items
        for (SaleDtos.CreateSaleItemRequest itemReq : req.items()) {
            addItemInternal(sale, itemReq, actor);
        }
        recalculate(sale);
        sale = saleRepo.save(sale);
        log.info("Sale created: {} by {}", sale.getInvoiceNo(), actor.getUsername());
        return mapper.toResponse(sale);
    }

    @Override
    public SaleDtos.PosCheckoutResponse checkout(SaleDtos.PosCheckoutRequest req, UserPrincipal actor) {
        SaleDtos.SaleResponse draft = create(new SaleDtos.CreateSaleRequest(
                req.customerId(), null, BigDecimal.ZERO, null, req.items()), actor);
        finalize(draft.id(), actor);

        SaleDtos.PaymentResponse payment = null;
        if (req.amountPaid().compareTo(BigDecimal.ZERO) > 0) {
            payment = paymentService.record(draft.id(), new SaleDtos.RecordPaymentRequest(
                    req.paymentMethod(), req.amountPaid(), null, null, null), actor);
        }

        Sale sale = saleRepo.findById(draft.id())
                .orElseThrow(() -> new ResourceNotFoundException("Sale", draft.id()));
        return new SaleDtos.PosCheckoutResponse(mapper.toResponse(sale), payment);
    }

    @Override
    @Transactional(readOnly = true)
    public SaleDtos.SaleResponse getById(UUID id) {
        Sale sale = saleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", id));
        SaleDtos.SaleResponse resp = mapper.toResponse(sale);
        // TODO: Load items + payments and set on response
        return resp;
    }

    @Override
    public SaleDtos.SaleResponse addItem(UUID saleId, SaleDtos.AddSaleItemRequest req, UserPrincipal actor) {
        Sale sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.DRAFT) {
            throw new BusinessException("SALE_NOT_DRAFT", "Cannot add items to a non-draft sale");
        }
        addItemInternal(sale, new SaleDtos.CreateSaleItemRequest(
                req.motorcycleId(), req.inventoryItemId(), req.description(), req.itemSku(),
                req.qty(), req.unitPrice(), req.lineDiscount()), actor);
        recalculate(sale);
        sale = saleRepo.save(sale);
        return mapper.toResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse removeItem(UUID saleId, UUID itemId, UserPrincipal actor) {
        Sale sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.DRAFT) {
            throw new BusinessException("SALE_NOT_DRAFT", "Cannot remove items from a non-draft sale");
        }
        saleItemRepo.findById(itemId).ifPresent(saleItemRepo::delete);
        recalculate(sale);
        sale = saleRepo.save(sale);
        return mapper.toResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse finalize(UUID saleId, UserPrincipal actor) {
        Sale sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        List<SaleItem> items = saleItemRepo.findBySaleId(saleId);
        if (items.isEmpty()) throw new BusinessException("EMPTY_SALE", "Cannot finalize a sale with no items");

        // Auto stock deduction
        for (SaleItem item : items) {
            if (item.getMotorcycleId() != null) {
                // Motorcycle sale — mark unit as SOLD
                // TODO: motorcycleService.updateStatus(motorcycleId, SOLD, sale_id, actor)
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
        // TODO: DailyActivityLog entry
        log.info("Sale finalized: {} by {}", sale.getInvoiceNo(), actor.getUsername());
        return mapper.toResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse refund(UUID saleId, SaleDtos.RefundRequest req, UserPrincipal actor) {
        Sale sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        // TODO: Create credit note — separate document referencing this sale
        sale.setStatus(SaleStatus.REFUNDED);
        sale = saleRepo.save(sale);
        log.info("Sale {} refunded by {} (reason: {})", sale.getInvoiceNo(), actor.getUsername(), req.reason());
        return mapper.toResponse(sale);
    }

    @Override
    public SaleDtos.SaleResponse cancel(UUID saleId, String reason, UserPrincipal actor) {
        Sale sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() == SaleStatus.INVOICED || sale.getStatus() == SaleStatus.PAID) {
            throw new BusinessException("CANNOT_CANCEL_INVOICED", "Cannot cancel an invoiced/paid sale — use refund");
        }
        sale.setStatus(SaleStatus.CANCELLED);
        sale.setCancelledAt(Instant.now());
        sale.setCancellationReason(reason);
        sale = saleRepo.save(sale);
        return mapper.toResponse(sale);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SaleDtos.SaleSummary> list(Instant start, Instant end, int page, int size) {
        // TODO: Implement paginated query with date filter
        return PagedResponse.of(List.of(), page, size, 0);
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
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal vat = taxable.multiply(new BigDecimal("0.13"));
        sale.setSubtotal(subtotal);
        sale.setTaxableAmount(taxable);
        sale.setVatAmount(vat);
        sale.setGrandTotal(taxable.add(vat));
    }

    private String generateInvoiceNo() {
        return "CFM-PKH-" + java.time.LocalDate.now().getYear() + "-" + System.currentTimeMillis() % 100000;
    }

    @Override
    @Transactional(readOnly = true)
    public SaleDtos.StatisticsResponse getStatistics() {
        long totalSales    = saleRepo.count();
        long pending       = saleRepo.countByStatus(SaleStatus.DRAFT)
                           + saleRepo.countByStatus(SaleStatus.PARTIAL);
        long completed     = saleRepo.countByStatus(SaleStatus.PAID);
        BigDecimal revenue = saleRepo.findAll().stream()
                .filter(s -> s.getStatus() == SaleStatus.PAID && s.getGrandTotal() != null)
                .map(Sale::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pendingPayments = saleRepo.findAll().stream()
                .filter(s -> s.getStatus() == SaleStatus.PARTIAL || s.getStatus() == SaleStatus.INVOICED)
                .map(s -> {
                    BigDecimal total = s.getGrandTotal() != null ? s.getGrandTotal() : BigDecimal.ZERO;
                    BigDecimal paid  = s.getPaidAmount() != null ? s.getPaidAmount() : BigDecimal.ZERO;
                    return total.subtract(paid);
                })
                .filter(a -> a.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaleDtos.StatisticsResponse(totalSales, pending, completed, revenue, pendingPayments);
    }
}
