package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.payment.PaymentDtos;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.SaleMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.sales.Payment;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import com.HimalayanAuto.CFMoto.repository.sales.PaymentRepository;
import com.HimalayanAuto.CFMoto.repository.sales.SaleRepository;
import com.HimalayanAuto.CFMoto.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod.*;
import static com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus.PAID;
import static com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus.PARTIAL;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepo;
    private final SaleRepository saleRepo;
    private final SaleMapper mapper;

    @Override
    public SaleDtos.PaymentResponse record(UUID saleId, SaleDtos.RecordPaymentRequest req, UserPrincipal actor) {
        Sale sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", saleId));

        Payment payment = new Payment();
        payment.setSale(sale);
        payment.setMethod(req.method());
        payment.setAmount(req.amount());
        payment.setReference(req.reference());
        payment.setBankOrPayer(req.bankOrPayer());
        payment.setInstrumentDate(req.instrumentDate());
        payment.setRecordedBy(actor.getId());

        // Cash and digital wallets clear immediately; cheques go to PENDING
        boolean immediateClear = switch (req.method()) {
            case CASH, ESEWA, KHALTI, FONEPAY, BANK_TRANSFER, FINANCE_COMPANY_DISBURSEMENT -> true;
            case CHEQUE -> false;
        };
        if (immediateClear) {
            payment.setStatus(PaymentStatus.CLEARED);
            payment.setClearedAt(Instant.now());
            // Update sale paid amount
            sale.setPaidAmount(sale.getPaidAmount().add(req.amount()));
            if (sale.getPaidAmount().compareTo(sale.getGrandTotal()) >= 0) {
                sale.setStatus(PAID);
                sale.setPaidAt(Instant.now());
            } else {
                sale.setStatus(PARTIAL);
            }
            saleRepo.save(sale);
        } else {
            payment.setStatus(PaymentStatus.PENDING);
        }

        payment = paymentRepo.save(payment);
        log.info("Payment recorded: {} NPR {} via {} for sale {} by {}",
                payment.getId(), payment.getAmount(), payment.getMethod(), sale.getInvoiceNo(), actor.getUsername());
        return mapper.toPaymentResponse(payment);
    }

    @Override
    public SaleDtos.PaymentResponse clearCheque(UUID paymentId, UserPrincipal actor) {
        Payment payment = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException("NOT_PENDING", "Only pending payments can be cleared");
        }
        payment.setStatus(PaymentStatus.CLEARED);
        payment.setClearedAt(Instant.now());
        payment = paymentRepo.save(payment);
        // Update sale paid amount
        Sale sale = payment.getSale();
        sale.setPaidAmount(sale.getPaidAmount().add(payment.getAmount()));
        if (sale.getPaidAmount().compareTo(sale.getGrandTotal()) >= 0) {
            sale.setStatus(PAID);
            sale.setPaidAt(Instant.now());
        } else {
            sale.setStatus(PARTIAL);
        }
        saleRepo.save(sale);
        log.info("Cheque cleared: {} by {}", paymentId, actor.getUsername());
        return mapper.toPaymentResponse(payment);
    }

    @Override
    public SaleDtos.PaymentResponse bounceCheque(UUID paymentId, String reason, UserPrincipal actor) {
        Payment payment = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        payment.setStatus(PaymentStatus.BOUNCED);
        payment = paymentRepo.save(payment);
        log.info("Cheque bounced: {} (reason: {}) by {}", paymentId, reason, actor.getUsername());
        return mapper.toPaymentResponse(payment);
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
}
