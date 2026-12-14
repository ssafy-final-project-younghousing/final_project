package com.youthhousing.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.youthhousing.auth.api.dto.KakaoLoginRequest;
import com.youthhousing.auth.config.AuthProperties;
import com.youthhousing.auth.kakao.KakaoOAuthClient;
import com.youthhousing.auth.kakao.KakaoOAuthClient.KakaoUser;
import com.youthhousing.auth.persistence.RefreshTokenMapper;
import com.youthhousing.auth.persistence.RefreshTokenRow;
import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.auth.persistence.UserRow;
import com.youthhousing.auth.token.AccessTokenProvider;
import com.youthhousing.auth.token.AccessTokenProviderTest;
import com.youthhousing.auth.token.RefreshTokens;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class AuthServiceTest {

    static final String REDIRECT = "http://localhost:3000/auth/kakao/callback";
    static final Instant NOW = Instant.parse("2026-12-14T03:00:00Z");
    static final LocalDateTime NOW_UTC = LocalDateTime.ofInstant(NOW, ZoneOffset.UTC);
    static final KakaoLoginRequest REQUEST = new KakaoLoginRequest("code-1", REDIRECT);

    KakaoOAuthClient kakao;
    UserMapper userMapper;
    RefreshTokenMapper refreshTokenMapper;
    AccessTokenProvider accessTokenProvider;
    AuthService service;

    // ───────────── (A) 준비: 테스트마다 새 가짜 부품으로 서비스 조립 ─────────────
    @BeforeEach
    void setUp() {
        kakao = mock(KakaoOAuthClient.class);
        userMapper = mock(UserMapper.class);
        refreshTokenMapper = mock(RefreshTokenMapper.class);
        accessTokenProvider = AccessTokenProviderTest.provider(NOW);
        var properties = new AuthProperties(null, new AuthProperties.RefreshToken(Duration.ofDays(14), true),
                new AuthProperties.Kakao("key", "", List.of(REDIRECT), null, null, null, null));
        service = new AuthService(kakao, userMapper, refreshTokenMapper, accessTokenProvider,
                new TransactionTemplate(mock(PlatformTransactionManager.class)), Clock.fixed(NOW, ZoneOffset.UTC),
                properties);

        // 진짜 DB의 useGeneratedKeys 흉내: insert하면 userId에 1024를 채워 넣는다
        doAnswer(inv -> {
            inv.<UserRow>getArgument(0).setUserId(1024L);
            return 1;
        }).when(userMapper).insert(any());
    }

    // ───────────── (B) 시나리오별 테스트 ─────────────
    @Test
    void 처음_로그인하면_가입시키고_isNewUser_true() {
        when(kakao.fetchUser("code-1", REDIRECT))
                .thenReturn(new KakaoUser("4012", "동건", "https://k.kakaocdn.net/p.jpg"));
        when(userMapper.findActiveByProvider("KAKAO", "4012")).thenReturn(Optional.empty());

        var outcome = service.loginWithKakao(REQUEST);

        ArgumentCaptor<UserRow> user = ArgumentCaptor.forClass(UserRow.class);
        verify(userMapper).insert(user.capture());
        assertThat(user.getValue()).extracting("provider", "providerUserId", "nickname", "lastLoginAt", "createdAt")
                .containsExactly("KAKAO", "4012", "동건", NOW_UTC, NOW_UTC);

        var result = outcome.result();
        assertThat(result.isNewUser()).isTrue();
        assertThat(result.tokenType()).isEqualTo("Bearer");
        assertThat(result.expiresIn()).isEqualTo(3600);
        assertThat(result.user()).extracting("userId", "nickname", "profileImageUrl")
                .containsExactly(1024L, "동건", "https://k.kakaocdn.net/p.jpg");
        assertThat(accessTokenProvider.verify(result.accessToken())).contains(1024L);
    }

    @Test
    void Refresh_토큰은_해시만_저장하고_만료는_14일_뒤() {
        when(kakao.fetchUser(anyString(), anyString())).thenReturn(new KakaoUser("4012", "동건", null));
        when(userMapper.findActiveByProvider("KAKAO", "4012")).thenReturn(Optional.empty());

        var outcome = service.loginWithKakao(REQUEST);

        ArgumentCaptor<RefreshTokenRow> token = ArgumentCaptor.forClass(RefreshTokenRow.class);
        verify(refreshTokenMapper).insert(token.capture());
        RefreshTokenRow row = token.getValue();
        assertThat(row.getUserId()).isEqualTo(1024L);
        assertThat(row.getTokenHash()).isEqualTo(RefreshTokens.hash(outcome.refreshToken())).hasSize(64)
                .isNotEqualTo(outcome.refreshToken());
        assertThat(row.getFamilyId()).hasSize(36);
        assertThat(row.getExpiresAt()).isEqualTo(NOW_UTC.plusDays(14));
        assertThat(row.getRevokedAt()).isNull();
    }

    @Test
    void 기존_사용자는_프로필과_로그인_시각을_갱신하고_isNewUser_false() {
        when(kakao.fetchUser(anyString(), anyString())).thenReturn(new KakaoUser("4012", "새닉네임", null));
        when(userMapper.findActiveByProvider("KAKAO", "4012")).thenReturn(Optional.of(
                new UserRow(7L, "KAKAO", "4012", "옛닉네임", "https://old.jpg", null, null, null, null)));

        var result = service.loginWithKakao(REQUEST).result();

        verify(userMapper, never()).insert(any());
        verify(userMapper).updateLogin(7L, "새닉네임", null, NOW_UTC);
        assertThat(result.isNewUser()).isFalse();
        assertThat(result.user()).extracting("userId", "nickname", "profileImageUrl").containsExactly(7L, "새닉네임", null);
    }

    @Test
    void 닉네임_동의가_없으면_새_사용자는_기본값_기존_사용자는_기존_닉네임() {
        when(kakao.fetchUser(anyString(), anyString())).thenReturn(new KakaoUser("1", null, null));
        when(userMapper.findActiveByProvider("KAKAO", "1")).thenReturn(Optional.empty());
        assertThat(service.loginWithKakao(REQUEST).result().user().nickname()).isEqualTo("사용자");

        when(userMapper.findActiveByProvider("KAKAO", "1")).thenReturn(Optional.of(
                new UserRow(7L, "KAKAO", "1", "옛닉네임", null, null, null, null, null)));
        assertThat(service.loginWithKakao(REQUEST).result().user().nickname()).isEqualTo("옛닉네임");
    }

    @Test
    void 긴_닉네임은_50자로_자르고_https가_아닌_이미지는_버린다() {
        when(kakao.fetchUser(anyString(), anyString()))
                .thenReturn(new KakaoUser("1", "가".repeat(60), "http://insecure.jpg"));
        when(userMapper.findActiveByProvider("KAKAO", "1")).thenReturn(Optional.empty());

        var user = service.loginWithKakao(REQUEST).result().user();

        assertThat(user.nickname()).hasSize(50);
        assertThat(user.profileImageUrl()).isNull();
    }

    @Test
    void 허용되지_않은_redirectUri는_카카오를_부르지_않고_KAKAO_CODE_INVALID() {
        assertThatThrownBy(() -> service.loginWithKakao(new KakaoLoginRequest("code-1", "https://evil.example/cb")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.KAKAO_CODE_INVALID));
        verifyNoInteractions(kakao, userMapper, refreshTokenMapper);
    }

    @Test
    void 동시_첫_로그인으로_가입이_겹치면_새_트랜잭션에서_기존_사용자로_로그인한다() {
        when(kakao.fetchUser(anyString(), anyString())).thenReturn(new KakaoUser("4012", "동건", null));
        when(userMapper.findActiveByProvider("KAKAO", "4012"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new UserRow(9L, "KAKAO", "4012", "동건", null, null, null, null, null)));
        doThrow(new DuplicateKeyException("uk_users_provider")).when(userMapper).insert(any());

        var result = service.loginWithKakao(REQUEST).result();

        assertThat(result.isNewUser()).isFalse();
        assertThat(result.user().userId()).isEqualTo(9L);
        verify(kakao).fetchUser(anyString(), anyString()); // 카카오는 한 번만 (인가 코드는 일회용)
        verify(refreshTokenMapper).insert(any());
        verify(userMapper).updateLogin(eq(9L), anyString(), any(), any());
    }
}