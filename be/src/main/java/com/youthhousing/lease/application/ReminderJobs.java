package com.youthhousing.lease.application;

import com.youthhousing.common.event.UserWithdrawn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Feature 3의 백그라운드 작업과 이벤트 처리.
 * <ul>
 *   <li>앱 시작: 알림이 없는 기존 계약에 알림 채우기</li>
 *   <li>1분마다: 시각이 지난 알림을 도착(SENT)으로 표시</li>
 *   <li>회원 탈퇴: 사용자의 계약 논리 삭제 + 대기 알림 취소. 탈퇴 트랜잭션 안에서 동기로 실행된다</li>
 * </ul>
 */
@Configuration
@EnableScheduling
public class ReminderJobs {

    private static final Logger log = LoggerFactory.getLogger(ReminderJobs.class);

    private final ReminderService reminderService;
    private final LeaseService leaseService;

    public ReminderJobs(ReminderService reminderService, LeaseService leaseService) {
        this.reminderService = reminderService;
        this.leaseService = leaseService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void backfillOnStartup() {
        try {
            reminderService.backfill();
        } catch (RuntimeException e) {
            // 알림 채우기 실패로 앱이 멈추지 않게 한다. 다음 시작 때 다시 시도한다.
            log.warn("reminder backfill failed", e);
        }
    }

    @Scheduled(initialDelayString = "PT20S", fixedDelayString = "PT1M")
    public void markDueReminders() {
        try {
            reminderService.markDue();
        } catch (RuntimeException e) {
            log.warn("marking due reminders failed", e);
        }
    }

    @EventListener
    public void onUserWithdrawn(UserWithdrawn event) {
        leaseService.deleteAllOfOwner(event.userId());
    }
}
