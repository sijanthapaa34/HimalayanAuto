package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.sales.Payment;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import com.HimalayanAuto.CFMoto.model.sales.SaleItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * Maps between Sales entities (Sale, SaleItem, Payment) and DTOs.
 */
@Mapper(componentModel = "spring")
public interface SaleMapper {

    SaleMapper INSTANCE = Mappers.getMapper(SaleMapper.class);

    @Mapping(target = "customerName", source = "customerName")
    @Mapping(target = "salespersonName", ignore = true)
    @Mapping(target = "outstanding", expression = "java(sale.getGrandTotal().subtract(sale.getPaidAmount()))")
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "payments", ignore = true)
    SaleDtos.SaleResponse toResponse(Sale sale);

    SaleDtos.SaleItemResponse toItemResponse(SaleItem item);

    SaleDtos.PaymentResponse toPaymentResponse(Payment payment);

    @Mapping(target = "customerName", ignore = true)
    @Mapping(target = "salespersonName", ignore = true)
    @Mapping(target = "outstanding", ignore = true)
    SaleDtos.SaleSummary toSummary(Sale sale);
}
