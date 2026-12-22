package com.youthhousing.lease.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ReminderScheduleTest {

    static final LocalDate END = LocalDate.of(2027, 3, 31);

    @Test
    void 종료일_60_30_7일_전_한국_오전_9시를_UTC로_돌려준다() {
        assertThat(ReminderSchedule.dueTimes(END, LocalDateTime.of(2026, 12, 17, 0, 0))).containsExactly(
                LocalDateTime.of(2027, 1, 30, 0, 0),
                LocalDateTime.of(2027, 3, 1, 0, 0),
                LocalDateTime.of(2027, 3, 24, 0, 0));
    }

    @Test
    void 이미_지난_시점은_빼고_정확히_그_시각도_뺀다() {
        assertThat(ReminderSchedule.dueTimes(END, LocalDateTime.of(2027, 3, 1, 0, 0)))
                .containsExactly(LocalDateTime.of(2027, 3, 24, 0, 0));
        assertThat(ReminderSchedule.dueTimes(END, LocalDateTime.of(2027, 3, 30, 0, 0))).isEmpty();
    }

    @Test
    void 알림이_종료일_며칠_전인지_한국_날짜로_계산한다() {
        assertThat(ReminderSchedule.daysBefore(END, LocalDateTime.of(2027, 3, 24, 0, 0))).isEqualTo(7);
        // UTC 3월 23일 15:00 = 한국 3월 24일 00:00
        assertThat(ReminderSchedule.daysBefore(END, LocalDateTime.of(2027, 3, 23, 15, 0))).isEqualTo(7);
    }
}
