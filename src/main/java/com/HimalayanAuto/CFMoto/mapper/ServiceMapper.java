package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import com.HimalayanAuto.CFMoto.model.service.JobCardPart;
import com.HimalayanAuto.CFMoto.model.service.ServiceAppointment;
import com.HimalayanAuto.CFMoto.model.service.TestRide;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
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

    @Mapping(target = "customerId",    source = "jobCard.customer.id")
    @Mapping(target = "customerName",  source = "jobCard.customer.name")
    @Mapping(target = "customerPhone", source = "jobCard.customer.phone")

    @Mapping(target = "motorcycleId",  source = "jobCard.motorcycle.id")
    @Mapping(target = "bikeBrand",     source = "jobCard.bikeDetails.brand")
    @Mapping(target = "bikeModel",     source = "jobCard.bikeDetails.model")
    @Mapping(target = "bikeRegNo",     source = "jobCard.bikeDetails.regNo")
    @Mapping(target = "bikeEngineNo",  source = "jobCard.bikeDetails.engineNo")
    @Mapping(target = "bikeColor",     source = "jobCard.bikeDetails.color")

    @Mapping(target = "serviceAdvisorId",   source = "jobCard.serviceAdvisor.id")
    @Mapping(target = "serviceAdvisorName", source = "jobCard.serviceAdvisor.fullName")
    @Mapping(target = "technicianId",       source = "jobCard.technician.id")
    @Mapping(target = "technicianName",     source = "jobCard.technician.fullName")
    @Mapping(target = "saleId",             source = "jobCard.sale.id")
    ServiceDtos.JobCardResponse toJobCardResponse(
            JobCard jobCard,
            List<ServiceDtos.JobCardPartResponse> parts
    );

    @Mapping(target = "customerName",   source = "customer.name")
    @Mapping(target = "customerPhone",  source = "customer.phone")
    @Mapping(target = "bikeBrand",     source = "jobCard.bikeDetails.brand")
    @Mapping(target = "bikeModel",     source = "jobCard.bikeDetails.model")
    @Mapping(target = "bikeRegNo",     source = "jobCard.bikeDetails.regNo")
    @Mapping(target = "technicianName", source = "technician.fullName")
    ServiceDtos.JobCardSummaryResponse toSummary(JobCard jobCard);

    ServiceDtos.JobCardPartResponse toJobCardPartResponse(JobCardPart part);

    @Named("complaintsToString")
    default String complaintsToString(List<String> complaints) {
        return complaints == null ? null : String.join(", ", complaints);
    }
}
