package com.youthhousing.config;

import com.youthhousing.common.auth.AuthUserIdArgumentResolver;
import com.youthhousing.common.auth.AuthUserResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * fe(Vite) 개발 서버는 개발자별로 포트가 3000~3007 사이에서 자동 증가하므로 그 포트들을 허용한다.
 * fe/vite.config.js의 server.port 범위와 맞춰 둘 것.
 * allowedOriginPatterns는 정규식이 아니다: "*" 와일드카드와 "[3000,3001]" 같은 포트 목록만 지원한다
 * ("300[0-7]"은 어떤 출처와도 맞지 않아 브라우저 POST가 403 Invalid CORS request가 된다).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** @Order 순서로 주입된다 (Bearer JWT → local 개발용 헤더). */
    private final List<AuthUserResolver> authUserResolvers;

    public WebConfig(List<AuthUserResolver> authUserResolvers) {
        this.authUserResolvers = authUserResolvers;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("http://localhost:[3000,3001,3002,3003,3004,3005,3006,3007]")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("X-Request-Id", "Location")
                .allowCredentials(true);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new AuthUserIdArgumentResolver(authUserResolvers));
    }
}
