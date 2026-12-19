package com.youthhousing.consultation.application;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.youthhousing.common.error.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class AnalysisRateLimiterTest {

    static final Instant START = Instant.parse("2026-12-17T03:00:00Z");

    /** 테스트에서 시간을 앞으로 돌리는 Clock */
    static class MutableClock extends Clock {
        Instant now = START;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    static ConsultationProperties properties(int perMinute) {
        return new ConsultationProperties("rule-based",
                new ConsultationProperties.Analysis(Duration.ofMinutes(5), perMinute, 1, 20, 20));
    }

    @Test
    void 분당_한도를_넘으면_429이고_1분이_지나면_다시_된다() {
        MutableClock clock = new MutableClock();
        AnalysisRateLimiter limiter = new AnalysisRateLimiter(properties(2), clock);

        limiter.acquire(1L);
        limiter.acquire(1L);
        assertThatThrownBy(() -> limiter.acquire(1L)).extracting("errorCode").isEqualTo(ErrorCode.AI_RATE_LIMITED);
        assertThatCode(() -> limiter.acquire(2L)).doesNotThrowAnyException();  // 사용자별로 따로 센다

        clock.now = START.plusSeconds(61);
        assertThatCode(() -> limiter.acquire(1L)).doesNotThrowAnyException();
    }
}
