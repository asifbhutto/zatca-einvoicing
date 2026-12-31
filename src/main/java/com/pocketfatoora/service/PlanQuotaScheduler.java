package com.pocketfatoora.service;

import com.pocketfatoora.entity.EgsUnit;
import com.pocketfatoora.repository.EgsUnitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class PlanQuotaScheduler {

    private final EgsUnitRepository egsUnitRepository;

    /**
     * Reset monthly invoice counter on the 1st of every month at midnight.
     */
    @Scheduled(cron = "0 0 0 1 * *")
    @Transactional
    public void resetMonthlyQuotas() {
        egsUnitRepository.findAll().forEach(unit -> {
            unit.setMonthlyInvoiceCount(0);
            unit.setQuotaResetDate(LocalDate.now().plusMonths(1));
        });
    }
}