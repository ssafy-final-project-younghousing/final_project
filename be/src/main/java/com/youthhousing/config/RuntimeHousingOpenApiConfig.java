package com.youthhousing.config;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!api-contract")
public class RuntimeHousingOpenApiConfig {
    @Bean
    OpenApiCustomizer runtimeHousingOperations() {
        return api -> {
            if (api.getPaths() == null) return;
            api.getPaths().values().forEach(path -> {
                path.readOperations().forEach(operation -> {
                    String id = operation.getOperationId();
                    if (id != null && id.startsWith("contract_")) {
                        operation.setOperationId(id.substring("contract_".length()));
                        operation.setDescription(
                            "실행 API. 계산·집 카드·지원 프로필·캐시 조회에 연결됩니다. "
                                + "미연결 공급자·AI는 503 또는 UNAVAILABLE을 반환하며 "
                                + "시연값을 생성하지 않습니다.");
                    }
                });
            });
        };
    }
}
