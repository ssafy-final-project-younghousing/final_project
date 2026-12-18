package com.youthhousing.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.auth.api.UserController;
import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.application.UserService;
import com.youthhousing.auth.token.RefreshTokenCookies;
import com.youthhousing.common.auth.AuthUserResolver;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * fe(Vite, localhost:3000~3007)에서 온 요청을 CORS가 허용하는지 확인한다.
 * Vite 프록시를 거쳐도 브라우저가 POST 등에 붙인 Origin 헤더는 그대로 전달되므로, 패턴이 틀리면 403이 된다.
 */
@WebMvcTest(UserController.class)
class WebConfigCorsTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    /** UserController가 탈퇴 응답에서 쓰는 쿠키 도우미. CORS 확인에는 필요 없어 가짜로 둔다. */
    @MockitoBean
    RefreshTokenCookies refreshTokenCookies;

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:3000", "http://localhost:3001", "http://localhost:3007"})
    void fe_개발_서버_포트에서_온_요청은_허용한다(String origin) throws Exception {
        mockMvc.perform(options("/api/auth/kakao/login")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        when(authUserResolver.resolve(any())).thenReturn(Optional.of(7L));
        when(userService.getMe(7L)).thenReturn(new UserProfile(7L, "동건", null));
        mockMvc.perform(get("/api/users/me").header("Origin", origin))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:3008", "http://localhost:8081", "https://evil.example"})
    void 그_밖의_출처는_거부한다(String origin) throws Exception {
        mockMvc.perform(options("/api/auth/kakao/login")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
