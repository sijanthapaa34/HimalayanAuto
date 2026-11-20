package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.ServiceMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.service.ServiceAppointment;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.service.ServiceAppointmentRepository;
import com.HimalayanAuto.CFMoto.service.ServiceAppointmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ServiceAppointmentServiceImpl implements ServiceAppointmentService {

    private final ServiceAppointmentRepository appointmentRepo;
    private final CustomerRepository customerRepo;
    private final ServiceMapper mapper;

    @Override
    public ServiceDtos.ServiceAppointmentResponse submitPublic(ServiceDtos.PublicServiceAppointmentRequest req) {
        Customer customer = customerRepo.findByPhoneAndDeletedAtIsNull(req.customerPhone())
                .orElseGet(() -> {
                    Customer c = new Customer();
                    c.setName(req.customerName());
                    c.setPhone(req.customerPhone());
                    c.setEmail(req.customerEmail());
                    c.setAcquisitionSource("website");
                    return customerRepo.save(c);
                });

        ServiceAppointment appt = new ServiceAppointment();
        appt.setCustomerId(customer.getId());
//        appt.setMotorcycleId(req.motorcycleId());
//        appt.setExternalBikeDetails(req.externalBikeDetails());
        appt.setScheduledAt(req.scheduledAt());
//        appt.setEstimatedDurationMinutes(req.estimatedDurationMinutes() != null ? req.estimatedDurationMinutes() : 60);
//        appt.setServiceType(req.serviceType());
//        appt.setComplaint(req.complaint());
        appt.setStatus(ServiceAppointmentStatus.REQUESTED);
        appt = appointmentRepo.save(appt);
        log.info("Service appointment booked: {} for {}", appt.getId(), customer.getPhone());
        return mapper.toAppointmentResponse(appt);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceDtos.ServiceAppointmentResponse getById(UUID id) {
        return mapper.toAppointmentResponse(appointmentRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ServiceAppointment", id)));
    }

    @Override
    public ServiceDtos.ServiceAppointmentResponse update(UUID id, ServiceDtos.UpdateServiceAppointmentRequest req, UserPrincipal actor) {
        ServiceAppointment appt = appointmentRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ServiceAppointment", id));
        if (req.serviceAdvisorId() != null) appt.setServiceAdvisorId(req.serviceAdvisorId());
        if (req.status() != null) {
            appt.setStatus(req.status());
            if (req.status() == ServiceAppointmentStatus.CONFIRMED) appt.setConfirmedAt(Instant.now());
            if (req.status() == ServiceAppointmentStatus.COMPLETED) appt.setCompletedAt(Instant.now());
            if (req.status().name().startsWith("CANCELLED")) {
                appt.setCancelledAt(Instant.now());
                appt.setCancellationReason(req.cancellationReason());
            }
        }
        appt = appointmentRepo.save(appt);
        return mapper.toAppointmentResponse(appt);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceDtos.ServiceAppointmentResponse> listByDateRange(UUID advisorId, ServiceAppointmentStatus status,
                                                                         Instant start, Instant end) {
        return appointmentRepo.findByDateRange(advisorId, status, start, end).stream()
                .map(mapper::toAppointmentResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceDtos.StatisticsResponse getStatistics() {
        long total     = appointmentRepo.count();
        long pending   = appointmentRepo.countByStatus(ServiceAppointmentStatus.REQUESTED);
        long confirmed = appointmentRepo.countByStatus(ServiceAppointmentStatus.CONFIRMED);
        long completed = appointmentRepo.countByStatus(ServiceAppointmentStatus.COMPLETED);
        long cancelled = appointmentRepo.countByStatus(ServiceAppointmentStatus.CANCELLED_BY_CUSTOMER)
                       + appointmentRepo.countByStatus(ServiceAppointmentStatus.CANCELLED_BY_SHOWROOM)
                       + appointmentRepo.countByStatus(ServiceAppointmentStatus.NO_SHOW);
        return new ServiceDtos.StatisticsResponse(total, pending, confirmed, completed, cancelled);
    }
}
