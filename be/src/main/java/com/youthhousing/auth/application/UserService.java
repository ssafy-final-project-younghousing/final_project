package com.youthhousing.auth.application;

import com.youthhousing.auth.api.dto.UserProfile;
import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.springframework.stereotype.Service;

/** 로그인한 사용자 본인의 정보 (GET /api/users/me). 탈퇴(DELETE)는 fe 연동 뒤에 추가한다. */
@Service
public class UserService {

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 밴드(JWT)는 DB를 보지 않고 검증하므로, 탈퇴 직후 최대 1시간은 밴드가 살아 있을 수 있다.
     * 그래서 여기서 DB로 한 번 더 확인하고, 탈퇴한 회원이면 "로그인 안 됨"(401)으로 돌려보낸다.
     */
    public UserProfile getMe(long userId) {
        return userMapper.findActiveById(userId)
                .map(user -> new UserProfile(user.getUserId(), user.getNickname(), user.getProfileImageUrl()))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REQUIRED));
    }
}