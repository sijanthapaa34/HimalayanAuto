package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.DailyLogAction;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.operations.DailyActivityLog;
import com.HimalayanAuto.CFMoto.repository.operations.DailyActivityLogRepository;
import com.HimalayanAuto.CFMoto.service.DailyActivityLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DailyActivityLogServiceImpl implements DailyActivityLogService {

    private final DailyActivityLogRepository logRepo;

    @Override
    public void log(DailyLogAction action, String entityType, UUID entityId,
                    String summary, BigDecimal amount, String customerName, String referenceNo,
                    UserPrincipal actor) {
        DailyActivityLog entry = new DailyActivityLog();
        entry.setLogDate(LocalDate.now());
        entry.setOccurredAt(Instant.now());
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setSummary(summary);
        entry.setAmount(amount);
        entry.setCustomerName(customerName);
        entry.setReferenceNo(referenceNo);
        entry.setUserId(actor != null ? actor.getId() : null);
        entry.setUserName(actor != null ? actor.getFullName() : "system");
        logRepo.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiscDtos.DailyLogResponse> getByDate(LocalDate date) {
        return logRepo.findByLogDateOrderByOccurredAtDesc(date).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiscDtos.DailyLogResponse> getByDateRange(LocalDate start, LocalDate end) {
        return logRepo.findByLogDateBetweenOrderByOccurredAtDesc(start, end).stream()
                .map(this::toResponse).toList();
    }

    private MiscDtos.DailyLogResponse toResponse(DailyActivityLog log) {
        return new MiscDtos.DailyLogResponse(
                log.getId(), log.getLogDate(), log.getOccurredAt(), log.getAction().name(),
                log.getEntityType(), log.getEntityId(), log.getSummary(), log.getAmount(),
                log.getCustomerName(), log.getReferenceNo(), log.getUserName()
        );
    }
}
