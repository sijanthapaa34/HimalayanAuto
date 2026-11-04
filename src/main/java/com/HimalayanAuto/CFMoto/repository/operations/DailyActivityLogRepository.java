package com.HimalayanAuto.CFMoto.repository.operations;

import com.HimalayanAuto.CFMoto.model.operations.DailyActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DailyActivityLogRepository extends JpaRepository<DailyActivityLog, UUID> {

    List<DailyActivityLog> findByLogDateOrderByOccurredAtDesc(LocalDate logDate);

    List<DailyActivityLog> findByLogDateBetweenOrderByOccurredAtDesc(LocalDate start, LocalDate end);
}
