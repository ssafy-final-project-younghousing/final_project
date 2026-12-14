package com.youthhousing.config;

import com.youthhousing.common.auth.DevHeaderAuthUserResolver;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * <b>local 프로필 전용</b>. Swagger UI의 Authorize 버튼에 X-Dev-User-Id 헤더를 추가해
 * 브라우저에서 바로 API를 호출할 수 있게 한다. bearerAuth(JWT)와 둘 중 하나만 넣어도 된다.
 * fe가 카카오 로그인으로 붙으면 DevHeaderAuthUserResolver와 함께 삭제한다.
 */
@Configuration
@Profile("local")
public class LocalDevOpenApiConfig {

    static final String SCHEME = "devUser";

    @Bean
    OpenApiCustomizer devUserHeaderCustomizer() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            openApi.getComponents().addSecuritySchemes(SCHEME, new SecurityScheme()
                    .type(SecurityScheme.Type.APIKEY)
                    .in(SecurityScheme.In.HEADER)
                    .name(DevHeaderAuthUserResolver.HEADER)
                    .description("local 전용 임시 인증. 사용자 ID를 넣으세요 (예: 1). 가짜 집 카드: 1·2(삭제됨)는 사용자 1, 3은 사용자 2."));
            openApi.addSecurityItem(new SecurityRequirement().addList(SCHEME));
        };
    }
}
