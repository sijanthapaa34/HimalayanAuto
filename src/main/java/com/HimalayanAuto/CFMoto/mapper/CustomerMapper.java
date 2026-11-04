package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.customer.CustomerDtos;
import com.HimalayanAuto.CFMoto.entity.crm.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * Maps between Customer entity and DTOs.
 */
@Mapper(componentModel = "spring")
public interface CustomerMapper {

    CustomerMapper INSTANCE = Mappers.getMapper(CustomerMapper.class);

    CustomerDtos.CustomerResponse toResponse(Customer customer);

    Customer toEntity(CustomerDtos.CreateCustomerRequest dto);

    // Note: UpdateCustomerRequest has nullable fields — use @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    // in the update method to skip nulls during merge.
}
