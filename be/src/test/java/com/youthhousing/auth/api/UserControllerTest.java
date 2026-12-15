package com.youthhousing.auth.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.application.UserService;
import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    @Test
    void 로그인한_사용자는_200과_내_프로필() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.of(7L));
        when(userService.getMe(7L)).thenReturn(new UserProfile(7L, "동건", null));

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(7))
                .andExpect(jsonPath("$.data.nickname").value("동건"))
                .andExpect(jsonPath("$.data.profileImageUrl").isEmpty())
                .andExpect(jsonPath("$.meta.requestId").isNotEmpty());
    }

    @Test
    void 밴드가_없거나_틀리면_서비스를_부르지_않고_401_AUTH_REQUIRED() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_REQUIRED"));

        verifyNoInteractions(userService);
    }

    @Test
    void 탈퇴한_사용자는_밴드가_살아_있어도_401_AUTH_REQUIRED() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.of(7L));
        when(userService.getMe(7L)).thenThrow(new BusinessException(ErrorCode.AUTH_REQUIRED));

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_REQUIRED"));
    }
}