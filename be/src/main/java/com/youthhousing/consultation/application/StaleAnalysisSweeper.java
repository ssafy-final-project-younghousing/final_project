package com.youthhousing.consultation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 멈춘 분석 정리 (consultation-erd.md "분석 중 멈춤"). 앱 재시작으로 실행이 사라졌거나 모델이 응답하지 않아
 * timeout(기본 5분)보다 오래 ANALYZING인 사건을 FAILED(AI_TIMEOUT)로 바꾼다. 사용자는 재분석으로 다시 시도한다.
 * 늦게 끝난 실행의 결과는 ANALYZING이 아니므로 저장되지 않는다 ({@link ConsultationAnalysisRunner}).
 */
@Component
public class StaleAnalysisSweeper {

    private static final Logger log = LoggerFactory.getLogger(StaleAnalysisSweeper.class);

    private final ConsultationMapper mapper;
    private final Duration timeout;
    private final Clock clock;

    public StaleAnalysisSweeper(ConsultationMapper mapper,
                                ConsultationProperties properties, Clock clock) {
        this.mapper = mapper;
        this.timeout = properties.analysis().timeout();
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT1M")
    public void failStaleAnalyses() {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
        int failed = mapper.failStaleAnalyses(now.minus(timeout), now);
        if (failed > 0) {
            log.warn("{} consultation analyses timed out after {}", failed, timeout);
        }
    }
}
