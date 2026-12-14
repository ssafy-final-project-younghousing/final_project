package com.youthhousing.auth.application;

import com.youthhousing.auth.api.dto.KakaoLoginRequest;
import com.youthhousing.auth.api.dto.LoginResult;
import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.config.AuthProperties;
import com.youthhousing.auth.kakao.KakaoOAuthClient;
import com.youthhousing.auth.kakao.KakaoOAuthClient.KakaoUser;
import com.youthhousing.auth.persistence.RefreshTokenMapper;
import com.youthhousing.auth.persistence.RefreshTokenRow;
import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.auth.persistence.UserRow;
import com.youthhousing.auth.token.AccessTokenProvider;
import com.youthhousing.auth.token.AccessTokenProvider.IssuedAccessToken;
import com.youthhousing.auth.token.RefreshTokens;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 카카오 로그인 (auth-erd.md "로그인" 규칙).
 * 1. redirectUri 허용 목록 확인 → 카카오 토큰 교환·사용자 조회 (DB 트랜잭션 밖)
 * 2. 카카오 회원번호로 활성 사용자 조회, 없으면 새로 만든다 (isNewUser)
 * 3. 새 family_id로 Refresh 토큰을 발급해 해시만 저장하고, Access JWT를 만든다
 */
@Service
public class AuthService {

    static final String PROVIDER_KAKAO = "KAKAO";
    static final String DEFAULT_NICKNAME = "사용자";
    static final int MAX_NICKNAME_LENGTH = 50;
    static final int MAX_PROFILE_IMAGE_URL_LENGTH = 500;

    // ───────────── (A) 필요한 부품들 ─────────────
    private final KakaoOAuthClient kakaoClient;
    private final UserMapper userMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final AccessTokenProvider accessTokenProvider;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final List<String> allowedRedirectUris;
    private final Duration refreshTokenTtl;

    public AuthService(KakaoOAuthClient kakaoClient, UserMapper userMapper, RefreshTokenMapper refreshTokenMapper,
                       AccessTokenProvider accessTokenProvider, TransactionTemplate transactionTemplate, Clock clock,
                       AuthProperties properties) {
        this.kakaoClient = kakaoClient;
        this.userMapper = userMapper;
        this.refreshTokenMapper = refreshTokenMapper;
        this.accessTokenProvider = accessTokenProvider;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
        this.allowedRedirectUris = properties.kakao().allowedRedirectUris();
        this.refreshTokenTtl = properties.refreshToken().ttl();
    }

    // ───────────── (B) 입구: 컨트롤러가 부름 ─────────────
    /** POST /api/auth/kakao/login */
    public LoginOutcome loginWithKakao(KakaoLoginRequest request) {
        if (!allowedRedirectUris.contains(request.redirectUri())) {
            throw new BusinessException(ErrorCode.KAKAO_CODE_INVALID);
        }
        KakaoUser kakaoUser = kakaoClient.fetchUser(request.authorizationCode(), request.redirectUri());
        try {
            return transactionTemplate.execute(status -> login(kakaoUser));
        } catch (DuplicateKeyException e) {
            // 같은 카카오 계정의 첫 로그인이 동시에 들어와 다른 요청이 먼저 가입시켰다.
            // 새 트랜잭션에서 다시 하면 그 사용자를 찾는다 (같은 트랜잭션은 스냅샷 때문에 못 본다).
            return transactionTemplate.execute(status -> login(kakaoUser));
        }
    }

    // ───────────── (C) DB 작업: 트랜잭션 안에서 실행 ─────────────
    private LoginOutcome login(KakaoUser kakaoUser) {
        LocalDateTime now = LocalDateTime.now(clock);
        String imageUrl = profileImageUrl(kakaoUser.profileImageUrl());

        // ① 회원 찾기 → 가입 또는 갱신
        var existing = userMapper.findActiveByProvider(PROVIDER_KAKAO, kakaoUser.providerUserId());
        boolean isNewUser = existing.isEmpty();
        UserRow user;
        if (isNewUser) {
            user = new UserRow(null, PROVIDER_KAKAO, kakaoUser.providerUserId(),
                    nickname(kakaoUser.nickname(), DEFAULT_NICKNAME), imageUrl, now, null, now, now);
            userMapper.insert(user);
        } else {
            user = existing.get();
            // 닉네임 동의를 철회했으면 기존 닉네임을 유지한다.
            user.setNickname(nickname(kakaoUser.nickname(), user.getNickname()));
            user.setProfileImageUrl(imageUrl);
            userMapper.updateLogin(user.getUserId(), user.getNickname(), imageUrl, now);
        }

        // ② 쿠폰: 원문은 돌려주고, 해시만 저장
        String refreshToken = RefreshTokens.generate();
        refreshTokenMapper.insert(new RefreshTokenRow(null, user.getUserId(), RefreshTokens.hash(refreshToken),
                UUID.randomUUID().toString(), now.plus(refreshTokenTtl), null, null, now));

        // ③ 손목 밴드
        IssuedAccessToken access = accessTokenProvider.issue(user.getUserId());
        LoginResult result = new LoginResult(access.token(), LoginResult.BEARER, access.expiresInSeconds(), isNewUser,
                new UserProfile(user.getUserId(), user.getNickname(), user.getProfileImageUrl()));
        return new LoginOutcome(result, refreshToken);
    }

    // ───────────── (D) 값 다듬기 도우미 ─────────────
    private static String nickname(String fromKakao, String fallback) {
        if (fromKakao == null || fromKakao.isBlank()) {
            return fallback;
        }
        String trimmed = fromKakao.strip();
        return trimmed.codePointCount(0, trimmed.length()) <= MAX_NICKNAME_LENGTH
                ? trimmed
                : trimmed.substring(0, trimmed.offsetByCodePoints(0, MAX_NICKNAME_LENGTH));
    }

    /** 컬럼 길이를 넘거나 https가 아니면 저장하지 않는다 (fe가 그대로 img src에 쓰므로). */
    private static String profileImageUrl(String url) {
        if (url == null || url.length() > MAX_PROFILE_IMAGE_URL_LENGTH || !url.startsWith("https://")) {
            return null;
        }
        return url;
    }

    // ───────────── (E) 결과 묶음 ─────────────
    /** 응답 본문과, Set-Cookie로만 내려 보낼 Refresh 토큰 원문 */
    public record LoginOutcome(LoginResult result, String refreshToken) {
    }
}