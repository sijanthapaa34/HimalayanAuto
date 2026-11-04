package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Payment methods supported in Nepal.
 *
 * Phase 1 (MVP): CASH, BANK_TRANSFER, CHEQUE — manual reconciliation.
 * Phase 2: ESEWA, KHALTI, FONEPAY — merchant account integration.
 * Phase 2: FINANCE — finance company disbursement for EMI purchases.
 */
public enum PaymentMethod {

    CASH,
    BANK_TRANSFER,
    CHEQUE,
    ESEWA,
    KHALTI,
    FONEPAY,
    FINANCE_COMPANY_DISBURSEMENT
}
