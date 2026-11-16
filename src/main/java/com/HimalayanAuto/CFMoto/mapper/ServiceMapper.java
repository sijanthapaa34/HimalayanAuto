package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import com.HimalayanAuto.CFMoto.model.service.JobCardPart;
import com.HimalayanAuto.CFMoto.model.service.ServiceAppointment;
import com.HimalayanAuto.CFMoto.model.service.TestRide;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * Maps between Service entities (TestRide, ServiceAppointment, JobCard) and DTOs.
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

    /**
     * Scalar fields map by name against the JobCard entity (customerName,
     * technicianName, ... are denormalized columns on the card). The parts
     * list comes from the second parameter — the service layer loads it from
     * JobCardPartRepository.
     */
    @Mapping(target = "parts", source = "parts")
    ServiceDtos.JobCardResponse toJobCardResponse(JobCard jobCard, List<ServiceDtos.JobCardPartResponse> parts);

    ServiceDtos.JobCardPartResponse toJobCardPartResponse(JobCardPart part);
}
