package com.youthhousing.auth.config;

import com.youthhousing.auth.kakao.KakaoOAuthClient;
import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(AuthProperties.class)
public class AuthConfig {

    /** 카카오 호출은 타임아웃을 짧게 둔다. 넘으면 502 KAKAO_PROVIDER_ERROR. */
    @Bean
    KakaoOAuthClient kakaoOAuthClient(RestClient.Builder builder, AuthProperties properties) {
        AuthProperties.Kakao kakao = properties.kakao();
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(kakao.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(kakao.readTimeout());
        return new KakaoOAuthClient(builder.requestFactory(requestFactory).build(), kakao);
    }
}
