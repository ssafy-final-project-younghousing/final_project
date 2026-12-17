package com.youthhousing.consultation.application;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 분석을 시작하는 요청의 사용자당 한도 (OQ-12, 기본 분당 10회). 넘으면 429 AI_RATE_LIMITED.
 * 최근 1분 안의 호출 시각을 사용자별로 기억하는 슬라이딩 윈도우다.
 * 메모리에 두므로 서버 한 대 기준이다. 여러 대로 늘리면 Redis 같은 공유 저장소로 옮긴다.
 */
@Component
public class AnalysisRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int limit;
    private final Clock clock;
    private final Map<Long, Deque<Instant>> calls = new ConcurrentHashMap<>();

    public AnalysisRateLimiter(ConsultationProperties properties, Clock clock) {
        this.limit = properties.analysis().ratePerMinute();
        this.clock = clock;
    }

    public void acquire(long userId) {
        Instant now = clock.instant();
        Instant windowStart = now.minus(WINDOW);
        Deque<Instant> recent = calls.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (recent) {
            while (!recent.isEmpty() && !recent.peekFirst().isAfter(windowStart)) {
                recent.pollFirst();
            }
            if (recent.size() >= limit) {
                throw new BusinessException(ErrorCode.AI_RATE_LIMITED);
            }
            recent.addLast(now);
        }
    }
}
