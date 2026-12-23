package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Closes ended months at startup (the app may have been off) and shortly after each midnight. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.inventory.auto-close", havingValue = "true", matchIfMissing = true)
public class AutomaticClosingJob {
    private final ClosingService closingService;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        closingService.closeEndedMonths();
    }

    @Scheduled(cron = "${app.inventory.auto-close-cron:0 5 * * * *}")
    public void onSchedule() {
        closingService.closeEndedMonths();
    }
}
