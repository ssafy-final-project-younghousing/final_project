package com.youthhousing.auth.kakao;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.youthhousing.auth.config.AuthProperties;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 카카오 OAuth: 인가 코드 → 카카오 Access 토큰 → 사용자 정보.
 * 카카오 토큰은 사용자 조회에만 쓰고 저장하지 않는다. 오류는
 * 사용자 쪽 문제(만료·재사용 코드, redirect URI 불일치)면 401 KAKAO_CODE_INVALID,
 * 그 밖(카카오 장애, 타임아웃, 우리 앱 키 설정 오류)이면 502 KAKAO_PROVIDER_ERROR.
 */
public class KakaoOAuthClient {

    private static final Logger log = LoggerFactory.getLogger(KakaoOAuthClient.class);

    private final RestClient restClient;
    private final AuthProperties.Kakao properties;

    public KakaoOAuthClient(RestClient restClient, AuthProperties.Kakao properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    // ───────────── (A) 바깥에서 부르는 유일한 메서드 ─────────────
    public KakaoUser fetchUser(String authorizationCode, String redirectUri) {
        String kakaoAccessToken = exchangeCode(authorizationCode, redirectUri);
        return fetchProfile(kakaoAccessToken);
    }

    // ───────────── (B) ① 번호표 → 카카오 토큰 ─────────────
    private String exchangeCode(String code, String redirectUri) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", properties.restApiKey());
        form.add("redirect_uri", redirectUri);
        form.add("code", code);
        if (properties.clientSecret() != null && !properties.clientSecret().isBlank()) {
            form.add("client_secret", properties.clientSecret());
        }
        try {
            TokenResponse response = restClient.post()
                    .uri(properties.authBaseUrl() + "/oauth/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
            if (response == null || response.accessToken() == null) {
                log.error("Kakao token response has no access_token");
                throw new BusinessException(ErrorCode.KAKAO_PROVIDER_ERROR);
            }
            return response.accessToken();
        } catch (HttpClientErrorException e) {
            // invalid_grant: 만료·이미 사용한 코드(KOE320), redirect_uri 불일치(KOE006) 등 → 사용자가 다시
            // 로그인하면 된다.
            // invalid_client 등 나머지 4xx는 우리 앱 키 설정 문제이므로 사용자 탓으로 돌리지 않는다.
            String body = e.getResponseBodyAsString();
            if (body.contains("\"invalid_grant\"")) {
                log.info("Kakao rejected authorization code: status={}", e.getStatusCode().value());
                throw new BusinessException(ErrorCode.KAKAO_CODE_INVALID);
            }
            log.error("Kakao token request rejected: status={} body={}", e.getStatusCode().value(), body);
            throw new BusinessException(ErrorCode.KAKAO_PROVIDER_ERROR);
        } catch (RestClientException e) {
            log.error("Kakao token request failed", e);
            throw new BusinessException(ErrorCode.KAKAO_PROVIDER_ERROR);
        }
    }

    // ───────────── (C) ② 카카오 토큰 → 회원 정보 ─────────────
    private KakaoUser fetchProfile(String kakaoAccessToken) {
        try {
            UserResponse response = restClient.get()
                    .uri(properties.apiBaseUrl() + "/v2/user/me")
                    .header("Authorization", "Bearer " + kakaoAccessToken)
                    .retrieve()
                    .body(UserResponse.class);
            if (response == null || response.id() == null) {
                log.error("Kakao user response has no id");
                throw new BusinessException(ErrorCode.KAKAO_PROVIDER_ERROR);
            }
            Profile profile = response.kakaoAccount() == null ? null : response.kakaoAccount().profile();
            String nickname = profile == null ? null : profile.nickname();
            String imageUrl = profile == null || Boolean.TRUE.equals(profile.isDefaultImage()) ? null
                    : profile.profileImageUrl();
            return new KakaoUser(Long.toString(response.id()), nickname, imageUrl);
        } catch (RestClientException e) {
            log.error("Kakao user request failed", e);
            throw new BusinessException(ErrorCode.KAKAO_PROVIDER_ERROR);
        }
    }

    // ───────────── (D) 결과: 바깥으로 내보내는 값 ─────────────
    /** 카카오 회원번호와 동의한 프로필. 닉네임·이미지는 동의하지 않았으면 null. */
    public record KakaoUser(String providerUserId, String nickname, String profileImageUrl) {
    }

    // ───────────── (E) 카카오 응답 JSON을 받는 그릇 (안에서만 씀) ─────────────
    record TokenResponse(@JsonProperty("access_token") String accessToken) {
    }

    record UserResponse(Long id, @JsonProperty("kakao_account") KakaoAccount kakaoAccount) {
    }

    record KakaoAccount(Profile profile) {
    }

    record Profile(String nickname,
            @JsonProperty("profile_image_url") String profileImageUrl,
            @JsonProperty("is_default_image") Boolean isDefaultImage) {
    }
}