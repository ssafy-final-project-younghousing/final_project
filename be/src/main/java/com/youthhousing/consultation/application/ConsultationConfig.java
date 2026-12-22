package com.youthhousing.consultation.application;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 상담 설정 바인딩 + 멈춘 분석 정리({@link StaleAnalysisSweeper})용 스케줄링 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(ConsultationProperties.class)
public class ConsultationConfig {
}
