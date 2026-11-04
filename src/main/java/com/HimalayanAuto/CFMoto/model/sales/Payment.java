package com.HimalayanAuto.CFMoto.model.sales;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Payment against a sale. A sale can have multiple payments
 * (e.g., booking deposit + finance disbursement + balance cash).
 *
 * outstanding = sale.grand_total - SUM(payments.amount WHERE status=CLEARED)
 *
 * CHEQUE payments start PENDING and move to CLEARED on bank clearance.
 * Digital wallet payments (ESEWA, KHALTI, FONEPAY) move directly to CLEARED
 * on webhook confirmation.
 *
 * The `reference` field captures:
 *   - CHEQUE: cheque number + bank name
 *   - BANK_TRANSFER: bank transaction reference
 *   - ESEWA/KHALTI/FONEPAY: gateway transaction ID
 *   - CASH: receipt number (manual)
 */
@Entity
@Table(name = "payments")
@Getter
@Setter
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod method;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    /** Method-specific reference: cheque no, transaction ID, receipt no. */
    @Column(length = 80)
    private String reference;

    /** For CHEQUE: bank name + branch. For ESEWA: payer mobile. */
    @Column(name = "bank_or_payer", length = 80)
    private String bankOrPayer;

    /** For CHEQUE: cheque date. For others: transaction date. */
    @Column(name = "instrument_date")
    private LocalDate instrumentDate;

    @Column(name = "cleared_at", columnDefinition = "TIMESTAMPTZ")
    private Instant clearedAt;

    /** Staff who recorded the payment. */
    @Column(name = "recorded_by", columnDefinition = "UUID")
    private UUID recordedBy;

    @Column(name = "is_reconciled", nullable = false)
    private Boolean isReconciled = false;
}
