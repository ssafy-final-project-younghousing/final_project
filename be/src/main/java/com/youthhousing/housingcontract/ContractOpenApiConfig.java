package com.youthhousing.housingcontract;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** 계약용 API를 기존 구현 API와 분리해 표시합니다. */
@Configuration
@Profile("api-contract")
public class ContractOpenApiConfig {
    @Bean
    GroupedOpenApi feature12ContractApi() {
        return GroupedOpenApi.builder()
                .group("feat1-feat2-contract")
                .packagesToScan("com.youthhousing.housingcontract.api")
                .addOpenApiCustomizer(api -> api.info(new io.swagger.v3.oas.models.info.Info()
                        .title("Feature 1·2 API 설계 계약")
                        .version("1.0.0-review")
                        .description("화면 기반 27개 REST 계약. 서비스 연결 전이며 Try it out은 503을 반환합니다. 금액은 Won/Manwon 접미사로 구분합니다.")))
                .build();
    }
}
