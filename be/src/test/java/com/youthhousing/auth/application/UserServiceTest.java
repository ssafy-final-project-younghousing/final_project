package com.youthhousing.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.youthhousing.auth.persistence.RefreshTokenMapper;
import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.auth.persistence.UserRow;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.event.UserWithdrawn;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 17, 3, 0);

    UserMapper userMapper;
    RefreshTokenMapper refreshTokenMapper;
    ApplicationEventPublisher events;
    UserService service;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        refreshTokenMapper = mock(RefreshTokenMapper.class);
        events = mock(ApplicationEventPublisher.class);
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new UserService(userMapper, refreshTokenMapper, events, clock);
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

    @Test
    void 닉네임은_앞뒤_공백을_지우고_저장한다() {
        when(userMapper.updateNickname(7L, "새 이름", NOW)).thenReturn(1);
        when(userMapper.findActiveById(7L)).thenReturn(Optional.of(
                new UserRow(7L, "KAKAO", "4012", "새 이름", null, null, null, null, null)));

        assertThat(service.updateNickname(7L, "  새 이름 ").nickname()).isEqualTo("새 이름");
    }

    @Test
    void 닉네임이_비었거나_20자를_넘거나_예약어면_400() {
        for (String bad : new String[] {"   ", "가".repeat(21), "탈퇴한 사용자", "줄\n바꿈"}) {
            assertThatThrownBy(() -> service.updateNickname(7L, bad))
                    .isInstanceOfSatisfying(BusinessException.class, e -> {
                        assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
                        assertThat(e.fields()).extracting("field").containsExactly("nickname");
                    });
        }
        assertThat(UserService.normalizeNickname("가".repeat(20))).hasSize(20);
        verify(userMapper, never()).updateNickname(any(Long.class), anyString(), any());
    }

    @Test
    void 탈퇴하면_개인정보를_지우고_토큰을_무효화한_뒤_이벤트를_발행한다() {
        when(userMapper.withdraw(7L, "탈퇴한 사용자", NOW)).thenReturn(1);

        service.withdraw(7L);

        verify(refreshTokenMapper).revokeAllActiveByUser(7L, NOW);
        verify(events).publishEvent(new UserWithdrawn(7L));
    }

    @Test
    void 이미_탈퇴했으면_401이고_아무것도_하지_않는다() {
        when(userMapper.withdraw(eq(7L), anyString(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.withdraw(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.AUTH_REQUIRED));
        verifyNoInteractions(refreshTokenMapper, events);
    }
}
