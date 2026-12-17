package com.youthhousing.lease.application;

import com.youthhousing.lease.api.dto.HomeCardSummary;
import com.youthhousing.lease.api.dto.ReminderItem;
import com.youthhousing.lease.domain.ReminderSchedule;
import com.youthhousing.lease.persistence.LeaseMapper;
import com.youthhousing.lease.persistence.LeaseVersionRow;
import com.youthhousing.lease.port.HomeCardQueryPort;
import com.youthhousing.lease.port.HomeCardRef;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 계약 만료 알림 (OQ-07 결정: 앱 안 일정·알림, 외부 발송 없음).
 * 등록·취소는 {@link LeaseService}가 계약을 바꾸는 트랜잭션 안에서 하고, 여기서는 조회·도착 처리·채우기를 한다.
 */
@Service
@Transactional(readOnly = true)
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final LeaseMapper leaseMapper;
    private final HomeCardQueryPort homeCardQueryPort;
    private final Clock clock;

    public ReminderService(LeaseMapper leaseMapper, HomeCardQueryPort homeCardQueryPort, Clock clock) {
        this.leaseMapper = leaseMapper;
        this.homeCardQueryPort = homeCardQueryPort;
        this.clock = clock;
    }

    /** GET /api/reminders — 내 계약의 받은 알림·예정 알림 (알림 시각 순) */
    public List<ReminderItem> listMine(long userId) {
        Map<Long, HomeCardRef> homes = homeCardQueryPort.findAllByOwner(userId).stream()
                .collect(Collectors.toMap(HomeCardRef::homeCardId, Function.identity()));
        if (homes.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = LocalDate.now(clock.withZone(ReminderSchedule.KOREA));
        return leaseMapper.findRemindersByHomeIds(homes.keySet()).stream()
                .map(row -> new ReminderItem(
                        row.getReminderId(),
                        row.getLeaseId(),
                        HomeCardSummary.from(homes.get(row.getHomeId())),
                        row.getEndDate(),
                        ReminderSchedule.daysBefore(row.getEndDate(), row.getDueAt()),
                        row.getDueAt().toInstant(ZoneOffset.UTC),
                        !row.getDueAt().isAfter(now),
                        row.getEndDate().toEpochDay() - today.toEpochDay()))
                .toList();
    }

    /** 알림 시각이 지난 PENDING을 SENT로 바꾼다 (스케줄러가 1분마다 부른다) */
    @Transactional
    public int markDue() {
        return leaseMapper.markDueReminders(LocalDateTime.now(clock));
    }

    /**
     * 알림 기능이 생기기 전에 등록한 계약처럼, 알림이 한 건도 없는 현재 이력에 알림을 채운다.
     * 앱이 뜰 때 한 번 부른다. 이미 알림이 있는 이력은 건드리지 않으므로 여러 번 불러도 같다.
     */
    @Transactional
    public int backfill() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = LocalDate.now(clock.withZone(ReminderSchedule.KOREA));
        int inserted = 0;
        for (LeaseVersionRow version : leaseMapper.findCurrentVersionsWithoutReminders(today)) {
            List<LocalDateTime> dueTimes = ReminderSchedule.dueTimes(version.getEndDate(), now);
            if (!dueTimes.isEmpty()) {
                inserted += leaseMapper.insertReminders(version.getLeaseVersionId(), dueTimes, now);
            }
        }
        if (inserted > 0) {
            log.info("reminder backfill: {} reminders scheduled", inserted);
        }
        return inserted;
    }
}
