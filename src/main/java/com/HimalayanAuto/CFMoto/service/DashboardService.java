package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.dashboard.DashboardDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

/**
 * Role-aware dashboard aggregation (ADMIN / SERVICE / SALES views all read
 * the same payload; the frontend picks the view from the logged-in role).
 *
 * One call builds everything the dashboard needs: 8 stat numbers, 4 chart
 * series and 8 lists, aggregated from sales, job cards, inventory,
 * appointments, purchases and customers. All "today"/"month" windows are
 * resolved in dealership time (app.business-timezone, default
 * Asia/Kathmandu), NOT server time.
 */
public interface DashboardService {

    /**
     * Build the full dashboard payload.
     *
     * @param actor the authenticated user — used only for the personal
     *              "My Sales Today" figure (salesperson view); may safely
     *              be any authenticated role, the payload itself is the
     *              same for everyone.
     */
    DashboardDtos.DashboardPayload get(UserPrincipal actor);
}
