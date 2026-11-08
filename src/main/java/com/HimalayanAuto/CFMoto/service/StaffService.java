package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.List;
import java.util.UUID;

/**
 * Staff management service (different from UserManagementService).
 *
 * 'Staff' = operational view of employees (schedules, performance, active
 * assignments, commission tracking). 'User' = account/security view
 * (credentials, roles, permissions, login).
 *
 * StaffController uses this for operational queries; UserController uses
 * UserManagementService for account CRUD.
 */
public interface StaffService {

    /** Active staff count by role category (sales vs service). */
    StaffSummaryResponse getStaffSummary();

    /** List staff on duty today (scheduled shifts). */
    List<StaffResponse> listOnDutyToday();

    /** List staff by role category: SALES or SERVICE. */
    List<StaffResponse> listByCategory(String category);

    /** Get a staff member's current workload: active inquiries, test rides, job cards. */
    StaffWorkloadResponse getWorkload(UUID staffId, UserPrincipal actor);

    /** Assign a staff member to a shift (Phase 2). */
    void assignShift(UUID staffId, java.time.LocalDate date, String shift, UserPrincipal actor);

    record StaffSummaryResponse(long totalStaff, long salesCategory, long serviceCategory, long onDutyNow) {}
    record StaffResponse(UUID id, String fullName, String email, String phone, String role, String category) {}
    record StaffWorkloadResponse(UUID staffId, String staffName, int activeInquiries, int todayTestRides,
                                   int activeJobCards, int pendingFollowUps) {}
}
