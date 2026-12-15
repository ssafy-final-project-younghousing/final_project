package com.youthhousing.config;

import com.youthhousing.common.auth.AuthUserId;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Configuration;

/**
 * code-first 명세(/v3/api-docs)의 공통 정보. 구현된 API의 정본은 이 문서다 (DEC-50).
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "청년 주거 안심 AI 비서 API — 구현",
                version = "0.1.0",
                description = "구현된 API만 나옵니다. 아직 구현 전인 API는 '설계 (design-first YAML)' 문서를 보세요 (DEC-50)."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "자체 발급 Access JWT. 클레임 sub = users.user_id, exp ≤ 1시간.")
@SecurityScheme(
        name = "refreshCookie",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.COOKIE,
        paramName = "refresh_token",
        description = "HttpOnly Refresh 토큰 쿠키. /api/auth/refresh, /api/auth/logout에서만 씁니다.")
public class OpenApiConfig {

    static {
        // @AuthUserId 파라미터는 요청 값이 아니라 인증 정보에서 채우므로 문서에서 숨긴다.
        SpringDocUtils.getConfig().addAnnotationsToIgnore(AuthUserId.class);
    }
}
