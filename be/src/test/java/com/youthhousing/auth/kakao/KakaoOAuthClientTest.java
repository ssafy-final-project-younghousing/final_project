package com.youthhousing.auth.kakao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.youthhousing.auth.config.AuthProperties;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KakaoOAuthClientTest {

    static final String REDIRECT = "http://localhost:3000/auth/kakao/callback";
    static final String TOKEN_URL = "https://kauth.kakao.com/oauth/token";
    static final String USER_URL = "https://kapi.kakao.com/v2/user/me";

    MockRestServiceServer server;
    KakaoOAuthClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        var properties = new AuthProperties.Kakao("rest-key", "", List.of(REDIRECT),
                "https://kauth.kakao.com", "https://kapi.kakao.com", Duration.ofSeconds(1), Duration.ofSeconds(1));
        client = new KakaoOAuthClient(builder.build(), properties);
    }

    /** ① 토큰 교환이 성공하는 가짜 응답. 우리가 보낸 form 값도 함께 검사한다. */
    void tokenOk() {
        server.expect(requestTo(TOKEN_URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().formDataContains(Map.of(
                        "grant_type", "authorization_code", "client_id", "rest-key",
                        "redirect_uri", REDIRECT, "code", "c1")))
                .andRespond(withSuccess("{\"access_token\":\"kakao-at\",\"token_type\":\"bearer\"}",
                        MediaType.APPLICATION_JSON));
    }

    @Test
    void 코드를_교환하고_회원번호와_프로필을_가져온다() {
        tokenOk();
        server.expect(requestTo(USER_URL)).andExpect(header("Authorization", "Bearer kakao-at"))
                .andRespond(withSuccess("""
                        {"id": 4012345678, "connected_at": "2026-12-14T03:00:00Z",
                         "kakao_account": {"profile": {"nickname": "동건", "is_default_image": false,
                           "profile_image_url": "https://k.kakaocdn.net/p.jpg"}}}
                        """, MediaType.APPLICATION_JSON));

        var user = client.fetchUser("c1", REDIRECT);

        assertThat(user.providerUserId()).isEqualTo("4012345678");
        assertThat(user.nickname()).isEqualTo("동건");
        assertThat(user.profileImageUrl()).isEqualTo("https://k.kakaocdn.net/p.jpg");
        server.verify();
    }

    @Test
    void 프로필_동의가_없거나_기본_이미지면_null() {
        tokenOk();
        server.expect(requestTo(USER_URL)).andRespond(withSuccess("""
                {"id": 1, "kakao_account": {"profile": {"nickname": null, "is_default_image": true,
                  "profile_image_url": "https://k.kakaocdn.net/default.jpg"}}}
                """, MediaType.APPLICATION_JSON));

        var user = client.fetchUser("c1", REDIRECT);

        assertThat(user.nickname()).isNull();
        assertThat(user.profileImageUrl()).isNull();
    }

    @Test
    void 만료되거나_재사용한_코드는_KAKAO_CODE_INVALID() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withBadRequest().contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"invalid_grant\",\"error_description\":\"authorization code not found\",\"error_code\":\"KOE320\"}"));

        assertThatThrownBy(() -> client.fetchUser("c1", REDIRECT))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.KAKAO_CODE_INVALID));
    }

    @Test
    void 앱_키_오류는_사용자_탓이_아니므로_KAKAO_PROVIDER_ERROR() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"invalid_client\",\"error_code\":\"KOE101\"}"));

        assertThatThrownBy(() -> client.fetchUser("c1", REDIRECT))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.KAKAO_PROVIDER_ERROR));
    }

    @Test
    void 카카오_서버_오류는_KAKAO_PROVIDER_ERROR() {
        tokenOk();
        server.expect(requestTo(USER_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.fetchUser("c1", REDIRECT))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.KAKAO_PROVIDER_ERROR));
    }
}