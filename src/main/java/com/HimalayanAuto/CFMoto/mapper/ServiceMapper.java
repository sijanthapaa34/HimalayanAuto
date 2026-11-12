package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;

import com.HimalayanAuto.CFMoto.model.service.JobCard;
import com.HimalayanAuto.CFMoto.model.service.JobCardPart;
import com.HimalayanAuto.CFMoto.model.service.ServiceAppointment;
import com.HimalayanAuto.CFMoto.model.service.TestRide;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * Maps between Service entities (TestRide, ServiceAppointment, JobCard, etc.) and DTOs.
 */
@Mapper(componentModel = "spring")
public interface ServiceMapper {

    ServiceMapper INSTANCE = Mappers.getMapper(ServiceMapper.class);

    // ===== Test Ride =====

    @Mapping(target = "customerName", ignore = true)
    @Mapping(target = "customerPhone", ignore = true)
    @Mapping(target = "motorcycleStockId", ignore = true)
    @Mapping(target = "interestedVariantName", ignore = true)
    @Mapping(target = "salespersonName", ignore = true)
    ServiceDtos.TestRideResponse toTestRideResponse(TestRide testRide);

    // ===== Service Appointment =====

    @Mapping(target = "customerName", ignore = true)
    @Mapping(target = "serviceAdvisorName", ignore = true)
    ServiceDtos.ServiceAppointmentResponse toAppointmentResponse(ServiceAppointment appointment);

    // ===== Job Card =====

    @Mapping(target = "customerName", ignore = true)
    @Mapping(target = "serviceAdvisorName", ignore = true)
    @Mapping(target = "technicianName", ignore = true)
    @Mapping(target = "parts", ignore = true)
    @Mapping(target = "labours", ignore = true)
    @Mapping(target = "events", ignore = true)
    ServiceDtos.JobCardResponse toJobCardResponse(JobCard jobCard);

    @Mapping(target = "consumedByName", ignore = true)
    ServiceDtos.JobCardPartResponse toJobCardPartResponse(JobCardPart part);
//
//    @Mapping(target = "technicianName", ignore = true)
//    ServiceDtos.JobCardLabourResponse toJobCardLabourResponse(JobCardLabour labour);
}
