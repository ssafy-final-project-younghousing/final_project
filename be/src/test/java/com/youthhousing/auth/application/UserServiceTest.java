package com.youthhousing.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.auth.persistence.UserRow;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    UserMapper userMapper;
    UserService service;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        service = new UserService(userMapper);
    }

    @Test
    void 활성_회원이면_화면에_필요한_세_값만_돌려준다() {
        when(userMapper.findActiveById(7L)).thenReturn(Optional.of(
                new UserRow(7L, "KAKAO", "4012", "동건", "https://k.kakaocdn.net/p.jpg", null, null, null, null)));

        var me = service.getMe(7L);

        assertThat(me).extracting("userId", "nickname", "profileImageUrl")
                .containsExactly(7L, "동건", "https://k.kakaocdn.net/p.jpg");
    }

    @Test
    void 탈퇴했거나_없는_회원이면_401_AUTH_REQUIRED() {
        when(userMapper.findActiveById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMe(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.AUTH_REQUIRED));
    }
}