package com.petcore.scheduler;

import com.petcore.service.CareScheduleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CareScheduleScheduler {

    private final CareScheduleService careScheduleService;

    @Scheduled(fixedRate = 86_400_000)
    public void checkOverdue() {
        try {
            careScheduleService.checkOverdue();
            log.info("Checked overdue care schedules");
        } catch (Exception e) {
            log.error("Failed to check overdue care schedules: {}", e.getMessage());
        }
    }

    @Scheduled(fixedRate = 86_400_000)
    public void sendReminders() {
        try {
            careScheduleService.sendReminders();
            log.info("Sent care schedule reminders");
        } catch (Exception e) {
            log.error("Failed to send care schedule reminders: {}", e.getMessage());
        }
    }
}
