package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.payment.PaymentDtos;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.SaleMapper;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.AuditLog;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.sales.Payment;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.identity.AuditLogRepository;
import com.HimalayanAuto.CFMoto.repository.sales.PaymentRepository;
import com.HimalayanAuto.CFMoto.repository.sales.SaleRepository;
import com.HimalayanAuto.CFMoto.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepo;
    private final SaleRepository saleRepo;
    private final SaleMapper mapper;
    private final CustomerRepository customerRepository;
    private final AuditLogRepository auditLogRepository;

    @Override
    public SaleDtos.PaymentResponse record(UUID saleId, SaleDtos.RecordPaymentRequest req, UserPrincipal actor) {
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() != SaleStatus.INVOICED && sale.getStatus() != SaleStatus.PARTIAL) {
            throw new BusinessException("SALE_NOT_PAYABLE", "Payments can only be recorded against an invoiced sale");
        }

        BigDecimal cleared = paymentRepo.sumClearedBySaleId(saleId);
        BigDecimal outstanding = sale.getGrandTotal().subtract(cleared);
        if (req.amount().compareTo(outstanding.max(BigDecimal.ZERO)) > 0) {
            throw new BusinessException("PAYMENT_EXCEEDS_BALANCE", "Payment amount exceeds the outstanding balance");
        }

        Payment payment = new Payment();
        payment.setSale(sale);
        payment.setMethod(req.method());
        payment.setAmount(req.amount());
        payment.setReference(req.reference());
        payment.setBankOrPayer(req.bankOrPayer());
        payment.setInstrumentDate(req.instrumentDate());
        payment.setRecordedBy(actor.getId());

        if (req.method() == PaymentMethod.CHEQUE) {
            payment.setStatus(PaymentStatus.PENDING);
        } else {
            payment.setStatus(PaymentStatus.CLEARED);
            payment.setClearedAt(Instant.now());
        }

        payment = paymentRepo.save(payment);
        SaleStatus previousSaleStatus = sale.getStatus();
        recalculateSalePayments(sale);
        if (sale.getStatus() != previousSaleStatus) {
            auditSaleStatus(actor, sale, previousSaleStatus, sale.getStatus(), null);
        }
        log.info("Payment recorded: {} NPR {} via {} for sale {} by {}",
                payment.getId(), payment.getAmount(), payment.getMethod(), sale.getInvoiceNo(), actor.getUsername());
        return mapper.toPaymentResponse(payment);
    }

    @Override
    public SaleDtos.PaymentResponse clearCheque(UUID paymentId, UserPrincipal actor) {
        return changeStatus(paymentId, new SaleDtos.ChangePaymentStatusRequest(PaymentStatus.CLEARED, null), actor);
    }

    @Override
    public SaleDtos.PaymentResponse bounceCheque(UUID paymentId, String reason, UserPrincipal actor) {
        return changeStatus(paymentId, new SaleDtos.ChangePaymentStatusRequest(PaymentStatus.BOUNCED, reason), actor);
    }

    @Override
    public SaleDtos.PaymentResponse changeStatus(
            UUID paymentId,
            SaleDtos.ChangePaymentStatusRequest req,
            UserPrincipal actor
    ) {
        Payment payment = paymentRepo.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (payment.getStatus() == req.status()) {
            return mapper.toPaymentResponse(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING || payment.getMethod() != PaymentMethod.CHEQUE) {
            throw new BusinessException("INVALID_PAYMENT_STATUS_TRANSITION",
                    "Only pending cheque payments can be cleared or bounced");
        }
        if (req.status() != PaymentStatus.CLEARED && req.status() != PaymentStatus.BOUNCED) {
            throw new BusinessException("INVALID_PAYMENT_STATUS_TRANSITION",
                    "Payments can only transition from PENDING to CLEARED or BOUNCED");
        }
        if (req.status() == PaymentStatus.BOUNCED && !StringUtils.hasText(req.reason())) {
            throw new BusinessException("BOUNCE_REASON_REQUIRED", "A reason is required to bounce a cheque");
        }

        UUID saleId = payment.getSale().getId();
        Sale sale = saleRepo.findByIdForUpdate(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));
        if (sale.getStatus() == SaleStatus.CANCELLED || sale.getStatus() == SaleStatus.REFUNDED
                || sale.getStatus() == SaleStatus.DRAFT) {
            throw new BusinessException("SALE_NOT_PAYABLE", "This sale cannot accept payment status changes");
        }
        if (req.status() == PaymentStatus.CLEARED) {
            BigDecimal cleared = paymentRepo.sumClearedBySaleId(saleId);
            if (cleared.add(payment.getAmount()).compareTo(sale.getGrandTotal()) > 0) {
                throw new BusinessException("PAYMENT_EXCEEDS_BALANCE",
                        "Clearing this cheque would exceed the sale balance");
            }
            payment.setClearedAt(Instant.now());
        } else {
            payment.setClearedAt(null);
        }
        PaymentStatus previousStatus = payment.getStatus();
        SaleStatus previousSaleStatus = sale.getStatus();
        payment.setStatus(req.status());
        payment = paymentRepo.save(payment);
        recalculateSalePayments(sale);
        auditStatus(actor, payment, previousStatus, req.status(), req.reason());
        if (sale.getStatus() != previousSaleStatus) {
            auditSaleStatus(actor, sale, previousSaleStatus, sale.getStatus(), req.reason());
        }
        log.info("Payment {} changed from {} to {} by {}", paymentId, previousStatus, req.status(), actor.getUsername());
        return mapper.toPaymentResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SaleDtos.PaymentListItem> list(
            PaymentMethod method,
            Instant start,
            Instant end,
            int page,
            int size
    ) {
        Page<Payment> result = paymentRepo.findByFilters(method, start, end, PageRequest.of(page, size));
        List<SaleDtos.PaymentListItem> content = result.getContent().stream()
                .map(payment -> {
                    SaleDtos.PaymentResponse response = mapper.toPaymentResponse(payment);
                    return new SaleDtos.PaymentListItem(
                            response.id(),
                            payment.getSale().getId(),
                            payment.getSale().getInvoiceNo(),
                            resolveCustomerName(payment.getSale()),
                            response.method(),
                            response.amount(),
                            response.status(),
                            response.reference(),
                            response.bankOrPayer(),
                            response.instrumentDate(),
                            response.clearedAt(),
                            response.recordedBy(),
                            response.createdAt()
                    );
                })
                .toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentDtos.StatisticsResponse getStatistics() {
        long totalPayments  = paymentRepo.count();
        long pendingCheques = paymentRepo.countByMethodAndStatus(PaymentMethod.CHEQUE, PaymentStatus.PENDING);
        long cleared        = paymentRepo.countByStatus(PaymentStatus.CLEARED);
        long bounced        = paymentRepo.countByMethodAndStatus(PaymentMethod.CHEQUE, PaymentStatus.BOUNCED);
        BigDecimal total    = paymentRepo.findAll().stream()
                .filter(p -> p.getStatus() == PaymentStatus.CLEARED && p.getAmount() != null)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PaymentDtos.StatisticsResponse(totalPayments, total, pendingCheques, cleared, bounced);
    }

    private void recalculateSalePayments(Sale sale) {
        BigDecimal cleared = paymentRepo.sumClearedBySaleId(sale.getId());
        sale.setPaidAmount(cleared);
        if (sale.getStatus() == SaleStatus.DRAFT || sale.getStatus() == SaleStatus.CANCELLED
                || sale.getStatus() == SaleStatus.REFUNDED) {
            return;
        }
        if (cleared.compareTo(sale.getGrandTotal()) >= 0) {
            sale.setStatus(SaleStatus.PAID);
            if (sale.getPaidAt() == null) {
                sale.setPaidAt(Instant.now());
            }
        } else if (cleared.signum() > 0) {
            sale.setStatus(SaleStatus.PARTIAL);
            sale.setPaidAt(null);
        } else {
            sale.setStatus(SaleStatus.INVOICED);
            sale.setPaidAt(null);
        }
        saleRepo.save(sale);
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

    private void auditStatus(
            UserPrincipal actor,
            Payment payment,
            PaymentStatus before,
            PaymentStatus after,
            String reason
    ) {
        AuditLog logEntry = new AuditLog();
        logEntry.setUserId(actor.getId());
        logEntry.setAction("payment.status_changed");
        logEntry.setEntityType("Payment");
        logEntry.setEntityId(payment.getId());
        logEntry.setDiff("{\"before\":\"" + before.name() + "\",\"after\":\"" + after.name() + "\"}");
        logEntry.setReason(reason);
        auditLogRepository.save(logEntry);
    }

    private void auditSaleStatus(
            UserPrincipal actor,
            Sale sale,
            SaleStatus before,
            SaleStatus after,
            String reason
    ) {
        AuditLog logEntry = new AuditLog();
        logEntry.setUserId(actor.getId());
        logEntry.setAction("sale.status_changed");
        logEntry.setEntityType("Sale");
        logEntry.setEntityId(sale.getId());
        logEntry.setDiff("{\"before\":\"" + before.name() + "\",\"after\":\"" + after.name() + "\"}");
        logEntry.setReason(reason);
        auditLogRepository.save(logEntry);
    }
}
