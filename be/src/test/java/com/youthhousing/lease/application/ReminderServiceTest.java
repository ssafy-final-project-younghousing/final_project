package com.youthhousing.lease.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;

import com.youthhousing.lease.persistence.LeaseMapper;
import com.youthhousing.lease.persistence.LeaseVersionRow;
import com.youthhousing.lease.persistence.ReminderRow;
import com.youthhousing.lease.port.HomeCardQueryPort;
import com.youthhousing.lease.port.HomeCardRef;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReminderServiceTest {

    // 한국 시각 2026-12-17 09:00
    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 17, 0, 0);

    LeaseMapper mapper;
    HomeCardQueryPort homeCards;
    ReminderService service;

    final HomeCardRef home = new HomeCardRef(10L, 1L, "○○빌라", "대전광역시 서구 ○○로 12", 5_000, null);

    @BeforeEach
    void setUp() {
        mapper = mock(LeaseMapper.class);
        homeCards = mock(HomeCardQueryPort.class);
        service = new ReminderService(mapper, homeCards, Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    @Test
    void 내_알림은_도착_여부와_D_day를_계산해_돌려준다() {
        when(homeCards.findAllByOwner(1L)).thenReturn(List.of(home));
        LocalDate end = LocalDate.of(2027, 1, 16);
        when(mapper.findRemindersByHomeIds(Set.of(10L))).thenReturn(List.of(
                new ReminderRow(1L, 7L, 10L, 11L, end, LocalDateTime.of(2026, 12, 17, 0, 0), "PENDING"),
                new ReminderRow(2L, 7L, 10L, 11L, end, LocalDateTime.of(2027, 1, 9, 0, 0), "PENDING")));

        var items = service.listMine(1L);

        assertThat(items).extracting("reminderId", "daysBefore", "arrived", "daysLeft").containsExactly(
                org.assertj.core.groups.Tuple.tuple(1L, 30, true, 30L),
                org.assertj.core.groups.Tuple.tuple(2L, 7, false, 30L));
        assertThat(items.getFirst().dueAt()).isEqualTo(Instant.parse("2026-12-17T00:00:00Z"));
        assertThat(items.getFirst().homeCard().homeCardId()).isEqualTo(10L);
    }

    @Test
    void 집_카드가_없으면_빈_목록이고_DB를_보지_않는다() {
        when(homeCards.findAllByOwner(1L)).thenReturn(List.of());

        assertThat(service.listMine(1L)).isEmpty();
        verify(mapper, never()).findRemindersByHomeIds(any());
    }

    @Test
    void 채우기는_남은_시점만_등록하고_모두_지났으면_건너뛴다() {
        LeaseVersionRow soon = new LeaseVersionRow(11L, 7L, 1, 1L, 0L,
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 20), NOW, NOW);
        LeaseVersionRow later = new LeaseVersionRow(12L, 8L, 1, 1L, 0L,
                LocalDate.of(2025, 1, 1), LocalDate.of(2027, 1, 16), NOW, NOW);
        when(mapper.findCurrentVersionsWithoutReminders(LocalDate.of(2026, 12, 17))).thenReturn(List.of(soon, later));
        when(mapper.insertReminders(anyLong(), any(), any())).thenAnswer(inv -> inv.<List<?>>getArgument(1).size());

        assertThat(service.backfill()).isEqualTo(1);

        verify(mapper, never()).insertReminders(11L, List.of(), NOW);
        verify(mapper).insertReminders(12L, List.of(LocalDateTime.of(2027, 1, 9, 0, 0)), NOW);
    }
}
