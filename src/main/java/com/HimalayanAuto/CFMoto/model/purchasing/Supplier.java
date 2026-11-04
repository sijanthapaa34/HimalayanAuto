package com.HimalayanAuto.CFMoto.model.purchasing;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Supplier of inventory items (parts + accessories) and/or motorcycles.
 *
 * For CFMoto Pokhara:
 *   - Primary supplier: Rishi Trade Center Pvt. Ltd. (the distributor)
 *   - Secondary suppliers: aftermarket parts distributors, accessory brands
 *
 * The `balanceNpr` field tracks outstanding payables to this supplier.
 * Updated by PurchaseOrder GRN and Payment transactions.
 */
@Entity
@Table(name = "suppliers", uniqueConstraints = {
    @UniqueConstraint(name = "uk_suppliers_pan", columnNames = "pan")
})
@Getter
@Setter
public class Supplier extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    /** Nepal PAN (Permanent Account Number) for tax records. */
    @Column(unique = true, length = 30)
    private String pan;

    @Column(length = 20)
    private String phone;

    @Column(length = 120)
    private String email;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(length = 60)
    private String contactPerson;

    @Column(name = "contact_phone", length = 20)
    private String contactPhone;

    /** Outstanding payable balance in NPR. Updated by PO + payment transactions. */
    @Column(name = "balance_npr", nullable = false, precision = 14, scale = 2)
    private BigDecimal balanceNpr = BigDecimal.ZERO;

    /** Payment terms: 'Net 30', 'COD', 'Advance'. */
    @Column(name = "payment_terms", length = 30)
    private String paymentTerms;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(columnDefinition = "TEXT")
    private String notes;
}
