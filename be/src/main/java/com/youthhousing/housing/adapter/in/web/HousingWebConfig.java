package com.youthhousing.housing.adapter.in.web;

import com.youthhousing.housing.application.query.LeaseType;

import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Locale;

/** 임대 조회 필터의 기존 HTTP 코드와 도메인 명칭을 웹 경계에서 변환합니다. */
@Configuration
public class HousingWebConfig implements WebMvcConfigurer {
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(
                String.class,
                LeaseType.class,
                value -> {
                    String normalized = value.toUpperCase(Locale.ROOT);
                    return LeaseType.valueOf(
                            "WOLSE".equals(normalized) ? "MONTHLY_RENT" : normalized);
                });
    }
}
