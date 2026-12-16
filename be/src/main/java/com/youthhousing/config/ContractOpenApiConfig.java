package com.youthhousing.config;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Feature 1·2 설계 API를 별도 Swagger 그룹으로 노출합니다. api-contract 프로필에서만 활성화되며, 업무 구현 API 문서와 구분합니다. */
@Configuration
@Profile("api-contract")
public class ContractOpenApiConfig {
    /** DEC-50에 따라 설계 스텁을 구현 API의 정본에서 제외합니다. */
    @Bean
    OpenApiCustomizer implementedApiOnly() {
        return api -> {
            if (api.getPaths() == null) {
                return;
            }
            api.getPaths()
                    .values()
                    .forEach(
                            path ->
                                    new java.util.ArrayList<>(path.readOperationsMap().entrySet())
                                            .forEach(
                                                    entry -> {
                                                        String operationId =
                                                                entry.getValue().getOperationId();
                                                        if (operationId != null
                                                                && operationId.startsWith(
                                                                        "contract_")) {
                                                            path.operation(entry.getKey(), null);
                                                        }
                                                    }));
            api.getPaths()
                    .entrySet()
                    .removeIf(entry -> entry.getValue().readOperations().isEmpty());
        };
    }

    @Bean
    GroupedOpenApi feature12ContractApi() {
        return GroupedOpenApi.builder()
                .group("feat1-feat2-contract")
                .displayName("검토 · Feature 1·2 (code-first, 미구현·503)")
                .packagesToScan(
                        "com.youthhousing.housing.adapter.in.web",
                        "com.youthhousing.housingsupport.api")
                // 기존 구현 API의 문서 정보가 바뀌지 않도록 별도 Info 객체를 사용한다.
                .addOpenApiCustomizer(
                        api ->
                                api.info(
                                        new io.swagger.v3.oas.models.info.Info()
                                                .title("Feature 1·2 API 설계 계약")
                                                .version("1.0.0-review")
                                                .description(
                                                        "화면 기반 27개 REST 계약. 서비스 연결 전이며 Try it out은"
                                                            + " 503을 반환합니다. 금액은 Won/Manwon 접미사로"
                                                            + " 구분합니다.")))
                .build();
    }
}
