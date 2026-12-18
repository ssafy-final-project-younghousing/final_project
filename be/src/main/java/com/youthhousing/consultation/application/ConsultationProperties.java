package com.youthhousing.consultation.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * application.yml의 {@code consultation.*}.
 *
 * @param analyzer 분석기 선택. {@code ollama}(기본, Spring AI + Ollama) 또는 {@code rule-based}(모델 없이 규칙으로, 개발·시연 대비용)
 */
@ConfigurationProperties("consultation")
public record ConsultationProperties(@DefaultValue("ollama") String analyzer, @DefaultValue Analysis analysis) {

    /**
     * @param timeout        이보다 오래 ANALYZING이면 FAILED(AI_TIMEOUT)로 정리한다
     * @param ratePerMinute  분석을 시작하는 요청의 사용자당 분당 한도 (OQ-12)
     * @param concurrency    동시에 돌리는 분석 수. 로컬 GPU 하나면 1
     * @param queueCapacity  대기열 크기. 넘치면 바로 FAILED(AI_UNAVAILABLE)
     * @param maxSources     한 번에 모델에 넘기는 근거 원문 수
     */
    public record Analysis(@DefaultValue("5m") Duration timeout,
                           @DefaultValue("10") int ratePerMinute,
                           @DefaultValue("1") int concurrency,
                           @DefaultValue("20") int queueCapacity,
                           @DefaultValue("20") int maxSources) {
    }
}
