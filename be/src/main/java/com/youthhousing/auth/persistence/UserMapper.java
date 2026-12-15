package com.youthhousing.auth.persistence;

import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {

    /** 탈퇴하지 않은 사용자. 탈퇴하면 provider_user_id가 NULL이 되어 다시 가입하면 새 user_id가 생긴다. */
    Optional<UserRow> findActiveByProvider(@Param("provider") String provider,
                                           @Param("providerUserId") String providerUserId);
    /** 회원번호로 탈퇴하지 않은 사용자를 찾는다 (refresh의 쿠폰 주인 확인, 내 정보 조회). */
    Optional<UserRow> findActiveById(@Param("userId") long userId);
    /** UNIQUE(provider, provider_user_id) 위반 시 DuplicateKeyException (동시 첫 로그인). */
    int insert(UserRow user);

    /** 로그인할 때마다 카카오 프로필과 마지막 로그인 시각을 갱신한다. */
    int updateLogin(@Param("userId") long userId,
                    @Param("nickname") String nickname,
                    @Param("profileImageUrl") String profileImageUrl,
                    @Param("now") LocalDateTime now);
}