package com.HimalayanAuto.CFMoto.model.catalog;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * One specification row per variant: key/value/unit triple.
 *
 * Examples:
 *   key='engine_type',        value='Liquid-cooled, 4-stroke', unit=null
 *   key='displacement',       value='449',                     unit='cc'
 *   key='max_power',          value='32.5',                    unit='kW @ 8500 rpm'
 *   key='fuel_capacity',      value='14',                      unit='L'
 *   key='ground_clearance',   value='220',                     unit='mm'
 *   key='abs',                value='Dual-channel',            unit=null
 *
 * Storing as rows (not a JSON column) enables:
 *   - Filtering models by spec (e.g., 'all bikes with ABS')
 *   - Comparison tables (model A vs model B side by side)
 *   - Translation of keys without duplicating values
 */
@Entity
@Table(
        name = "specifications",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_specs_variant_key",
                        columnNames = {"variant_id", "spec_key"}
                )
        }
)
@Getter
@Setter
public class Specification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private Variant variant;

    @Column(name = "spec_key", nullable = false, length = 60)
    private String key;

    @Column(name = "value", nullable = false, length = 120)
    private String value;

    @Column(length = 30)
    private String unit;

    @Column(name = "spec_group", nullable = false, length = 30)
    private String group;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;
}