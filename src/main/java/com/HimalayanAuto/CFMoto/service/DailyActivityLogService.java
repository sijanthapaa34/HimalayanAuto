package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.DailyLogAction;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.time.LocalDate;
import java.util.List;

public interface DailyActivityLogService {
    void log(DailyLogAction action, String entityType, java.util.UUID entityId,
             String summary, java.math.BigDecimal amount, String customerName, String referenceNo,
             UserPrincipal actor);

    List<MiscDtos.DailyLogResponse> getByDate(LocalDate date);
    List<MiscDtos.DailyLogResponse> getByDateRange(LocalDate start, LocalDate end);
}
