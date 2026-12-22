package com.youthhousing.auth.application;

import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.persistence.RefreshTokenMapper;
import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.event.UserWithdrawn;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 로그인한 사용자 본인의 정보: 조회 · 닉네임 수정 · 탈퇴 (GET·PATCH·DELETE /api/users/me). */
@Service
public class UserService {

    static final int MAX_NICKNAME_LENGTH = 20;
    static final String WITHDRAWN_NICKNAME = "탈퇴한 사용자";

    private final UserMapper userMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public UserService(UserMapper userMapper, RefreshTokenMapper refreshTokenMapper,
                       ApplicationEventPublisher events, Clock clock) {
        this.userMapper = userMapper;
        this.refreshTokenMapper = refreshTokenMapper;
        this.events = events;
        this.clock = clock;
    }

    /**
     * 밴드(JWT)는 DB를 보지 않고 검증하므로, 탈퇴 직후 최대 1시간은 밴드가 살아 있을 수 있다.
     * 그래서 여기서 DB로 한 번 더 확인하고, 탈퇴한 회원이면 "로그인 안 됨"(401)으로 돌려보낸다.
     */
    @Transactional(readOnly = true)
    public UserProfile getMe(long userId) {
        return userMapper.findActiveById(userId)
                .map(user -> new UserProfile(user.getUserId(), user.getNickname(), user.getProfileImageUrl()))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REQUIRED));
    }

    /** PATCH /api/users/me — 닉네임 수정. 이후 로그인해도 카카오 닉네임으로 덮어쓰지 않는다. */
    @Transactional
    public UserProfile updateNickname(long userId, String requested) {
        String nickname = normalizeNickname(requested);
        if (userMapper.updateNickname(userId, nickname, LocalDateTime.now(clock)) != 1) {
            throw new BusinessException(ErrorCode.AUTH_REQUIRED);
        }
        return getMe(userId);
    }

    /**
     * DELETE /api/users/me — 탈퇴 (auth-erd.md "탈퇴").
     * 한 트랜잭션에서 개인 정보를 지우고 Refresh 토큰을 모두 무효화한 뒤, 탈퇴 이벤트를 발행한다.
     * 이벤트는 같은 트랜잭션 안에서 동기로 처리되므로(@EventListener), 기능별 데이터 정리가 실패하면 탈퇴도 되돌아간다.
     * <p>
     * TODO(auth): 카카오 연결 끊기(unlink)는 카카오 Admin 키 설정이 생기면 커밋 뒤에 호출한다. 지금은 생략한다.
     */
    @Transactional
    public void withdraw(long userId) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (userMapper.withdraw(userId, WITHDRAWN_NICKNAME, now) != 1) {
            throw new BusinessException(ErrorCode.AUTH_REQUIRED);
        }
        refreshTokenMapper.revokeAllActiveByUser(userId, now);
        events.publishEvent(new UserWithdrawn(userId));
    }

    static String normalizeNickname(String requested) {
        String nickname = requested == null ? "" : requested.strip();
        if (nickname.isEmpty()) {
            throw BusinessException.field(ErrorCode.INVALID_REQUEST, "nickname", "닉네임을 입력해 주세요.");
        }
        if (nickname.codePointCount(0, nickname.length()) > MAX_NICKNAME_LENGTH) {
            throw BusinessException.field(ErrorCode.INVALID_REQUEST, "nickname",
                    "닉네임은 " + MAX_NICKNAME_LENGTH + "자 이하로 입력해 주세요.");
        }
        if (nickname.codePoints().anyMatch(Character::isISOControl)) {
            throw BusinessException.field(ErrorCode.INVALID_REQUEST, "nickname", "닉네임에 쓸 수 없는 문자가 있어요.");
        }
        if (WITHDRAWN_NICKNAME.equals(nickname)) {
            throw BusinessException.field(ErrorCode.INVALID_REQUEST, "nickname", "쓸 수 없는 닉네임이에요.");
        }
        return nickname;
    }
}
