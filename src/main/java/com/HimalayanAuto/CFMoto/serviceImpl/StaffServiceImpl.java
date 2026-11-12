package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.StaffService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class StaffServiceImpl implements StaffService {
    @Override
    public StaffSummaryResponse getStaffSummary() {
        return null;
    }

    @Override
    public List<StaffResponse> listOnDutyToday() {
        return List.of();
    }

    @Override
    public List<StaffResponse> listByCategory(String category) {
        return List.of();
    }

    @Override
    public StaffWorkloadResponse getWorkload(UUID staffId, UserPrincipal actor) {
        return null;
    }

    @Override
    public void assignShift(UUID staffId, LocalDate date, String shift, UserPrincipal actor) {

    }
}
