package com.youthhousing.auth.application;

import com.youthhousing.auth.api.dto.AccessTokenResult;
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
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 카카오 로그인과 Refresh 토큰 교체 (auth-erd.md "로그인"·"재발급"·"재사용 감지" 규칙).
 * 로그인
 * 1. redirectUri 허용 목록 확인 → 카카오 토큰 교환·사용자 조회 (DB 트랜잭션 밖)
 * 2. 카카오 회원번호로 활성 사용자 조회, 없으면 새로 만든다 (isNewUser)
 * 3. 새 family_id로 Refresh 토큰을 발급해 해시만 저장하고, Access JWT를 만든다
 * 재발급 (엄격)
 * - 쿠폰은 한 번만 쓸 수 있다. 쓰면 같은 family의 새 쿠폰으로 바뀌고 옛 쿠폰은 무효화된다.
 * - 이미 무효화된 쿠폰이 다시 오면 탈취로 보고 그 회원의 활성 쿠폰을 모두 무효화한다.
 * - 그래서 fe는 refresh 요청을 한 번에 하나만 보내야 한다 (single-flight).
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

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
    private final AuthProperties.Kakao kakao;
    private final List<String> allowedRedirectUris;
    private final String propertiesFrontendBaseUrl;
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
        this.kakao = properties.kakao();
        this.allowedRedirectUris = properties.kakao().allowedRedirectUris();
        this.propertiesFrontendBaseUrl = properties.kakao().frontendBaseUrl();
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

    public String authorizationUrl(java.util.UUID state) {
        return org.springframework.web.util.UriComponentsBuilder.fromUriString(kakao.authBaseUrl())
            .path("/oauth/authorize")
            .queryParam("client_id", kakao.restApiKey())
            .queryParam("response_type", "code")
            .queryParam("redirect_uri", "{callback}")
            .queryParam("state", state)
            .encode().buildAndExpand(kakaoCallbackUri()).toUriString();
    }

    public String kakaoCallbackUri() { return allowedRedirectUris.getFirst(); }

    public String frontendBaseUrl() { return propertiesFrontendBaseUrl; }

    /** POST /api/auth/refresh. 쿠폰을 새 쿠폰으로 바꾸고 새 손목 밴드를 준다. */
    public RefreshOutcome refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.AUTH_REFRESH_INVALID);
        }
        // 실패도 트랜잭션은 커밋하고(재사용 감지의 전체 무효화를 남기려고), 401은 커밋 뒤에 던진다.
        return transactionTemplate.execute(status -> rotate(refreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REFRESH_INVALID));
    }

    /** POST /api/auth/logout. 쿠폰이 살아 있으면 무효화한다. 없거나 이미 무효여도 조용히 끝낸다 (멱등). */
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        transactionTemplate.executeWithoutResult(status -> {
            LocalDateTime now = LocalDateTime.now(clock);
            refreshTokenMapper.findByHashForUpdate(RefreshTokens.hash(refreshToken))
                    .filter(token -> token.getRevokedAt() == null)
                    .ifPresent(token -> refreshTokenMapper.revoke(token.getTokenId(), null, now));
        });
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
            // 닉네임은 가입 때만 카카오 값을 쓰고, 이후에는 사용자가 앱에서 바꾼 값을 유지한다 (PATCH /api/users/me).
            user.setProfileImageUrl(imageUrl);
            userMapper.updateLogin(user.getUserId(), imageUrl, now);
        }

        // ② 쿠폰: 원문은 돌려주고, 해시만 저장 (로그인마다 새 family)
        IssuedRefreshToken refresh = issueRefreshToken(user.getUserId(), UUID.randomUUID().toString(), now);

        // ③ 손목 밴드
        IssuedAccessToken access = accessTokenProvider.issue(user.getUserId());
        LoginResult result = new LoginResult(access.token(), LoginResult.BEARER, access.expiresInSeconds(), isNewUser,
                new UserProfile(user.getUserId(), user.getNickname(), user.getProfileImageUrl()));
        return new LoginOutcome(result, refresh.token());
    }

    /** 실패는 예외 대신 empty로 돌려준다. 예외를 던지면 롤백되어 재사용 감지의 전체 무효화도 사라진다. */
    private Optional<RefreshOutcome> rotate(String raw) {
        LocalDateTime now = LocalDateTime.now(clock);

        // ① 해시로 찾으면서 그 줄을 잠근다 (같은 쿠폰의 동시 요청은 여기서 줄을 선다)
        Optional<RefreshTokenRow> found = refreshTokenMapper.findByHashForUpdate(RefreshTokens.hash(raw));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        RefreshTokenRow current = found.get();

        // ② 이미 쓴 쿠폰이 또 왔다 → 탈취로 보고 이 회원의 쿠폰을 전부 무효화
        if (current.getRevokedAt() != null) {
            int revoked = refreshTokenMapper.revokeAllActiveByUser(current.getUserId(), now);
            log.warn("Refresh 토큰 재사용 감지: userId={}, familyId={}, 무효화한 활성 토큰={}개",
                    current.getUserId(), current.getFamilyId(), revoked);
            return Optional.empty();
        }

        // ③ 기한 지남 (now >= expiresAt)
        if (!now.isBefore(current.getExpiresAt())) {
            return Optional.empty();
        }

        // ④ 탈퇴한 회원
        if (userMapper.findActiveById(current.getUserId()).isEmpty()) {
            return Optional.empty();
        }

        // ⑤ 교체: 새 쿠폰을 먼저 넣어 번호를 얻고 → 옛 쿠폰을 무효화하며 그 번호를 연결
        IssuedRefreshToken next = issueRefreshToken(current.getUserId(), current.getFamilyId(), now);
        refreshTokenMapper.revoke(current.getTokenId(), next.tokenId(), now);

        IssuedAccessToken access = accessTokenProvider.issue(current.getUserId());
        return Optional.of(new RefreshOutcome(
                new AccessTokenResult(access.token(), LoginResult.BEARER, access.expiresInSeconds()), next.token()));
    }

    /** 쿠폰 원문을 만들고 해시만 저장한다. 기한은 지금부터 14일 (재발급마다 다시 계산). */
    private IssuedRefreshToken issueRefreshToken(long userId, String familyId, LocalDateTime now) {
        String raw = RefreshTokens.generate();
        RefreshTokenRow row = new RefreshTokenRow(null, userId, RefreshTokens.hash(raw), familyId,
                now.plus(refreshTokenTtl), null, null, now);
        refreshTokenMapper.insert(row); // useGeneratedKeys → row.tokenId가 채워진다
        return new IssuedRefreshToken(row.getTokenId(), raw);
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

    /** refresh 응답 본문과, Set-Cookie로만 내려 보낼 새 Refresh 토큰 원문 */
    public record RefreshOutcome(AccessTokenResult result, String refreshToken) {
    }

    /** 방금 저장한 쿠폰의 번호(옛 쿠폰과 연결용)와 원문 */
    private record IssuedRefreshToken(long tokenId, String token) {
    }
}
