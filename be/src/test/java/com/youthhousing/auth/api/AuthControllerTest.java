package com.youthhousing.auth.api;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.auth.api.dto.LoginResult;
import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.application.AuthService;
import com.youthhousing.auth.application.AuthService.LoginOutcome;
import com.youthhousing.auth.config.AuthProperties;
import com.youthhousing.auth.token.RefreshTokenCookies;
import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(AuthControllerTest.CookieConfig.class)
class AuthControllerTest {

    static final String BODY = """
            {"authorizationCode": "code-1", "redirectUri": "http://localhost:3000/auth/kakao/callback"}
            """;

    // ───────────── (A) 웹 계층 테스트에 추가로 필요한 bean ─────────────
    @TestConfiguration
    @EnableConfigurationProperties(AuthProperties.class)
    @Import(RefreshTokenCookies.class)
    static class CookieConfig {
    }

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AuthService authService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    // ───────────── (B) 테스트 ─────────────
    @Test
    void 로그인_성공은_200_본문에_Access_토큰_쿠키에_Refresh_토큰() throws Exception {
        when(authService.loginWithKakao(any())).thenReturn(new LoginOutcome(
                new LoginResult("jwt-abc", "Bearer", 3600, true, new UserProfile(1024L, "사용자", null)), "refresh-xyz"));

        mockMvc.perform(post("/api/auth/kakao/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").value("jwt-abc"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(3600))
                .andExpect(jsonPath("$.data.isNewUser").value(true))
                .andExpect(jsonPath("$.data.user.userId").value(1024))
                .andExpect(jsonPath("$.data.user.nickname").value("사용자"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.meta.requestId").isNotEmpty())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Set-Cookie", allOf(
                        containsString("refresh_token=refresh-xyz"), containsString("Path=/api/auth"),
                        containsString("Max-Age=1209600"), containsString("HttpOnly"),
                        containsString("Secure"), containsString("SameSite=Lax"))));
    }

    @Test
    void 인가_코드나_redirectUri가_없으면_400_INVALID_REQUEST() throws Exception {
        mockMvc.perform(post("/api/auth/kakao/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.error.fields[*].field").value(
                        containsInAnyOrder("authorizationCode", "redirectUri")));
    }

    @Test
    void 인가_코드가_틀리면_401_KAKAO_CODE_INVALID이고_쿠키를_주지_않는다() throws Exception {
        when(authService.loginWithKakao(any())).thenThrow(new BusinessException(ErrorCode.KAKAO_CODE_INVALID));

        mockMvc.perform(post("/api/auth/kakao/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("KAKAO_CODE_INVALID"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void 카카오_장애는_502_KAKAO_PROVIDER_ERROR() throws Exception {
        when(authService.loginWithKakao(any())).thenThrow(new BusinessException(ErrorCode.KAKAO_PROVIDER_ERROR));

        mockMvc.perform(post("/api/auth/kakao/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value("KAKAO_PROVIDER_ERROR"));
    }
}