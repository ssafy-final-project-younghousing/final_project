package com.youthhousing.auth.persistence;

import java.time.LocalDateTime;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RefreshTokenMapper {

    int insert(RefreshTokenRow token);

    /** 쿠폰 해시로 찾고 행을 잠근다. 같은 쿠폰으로 동시에 들어온 요청은 앞 요청이 끝날 때까지 기다린다. */
    Optional<RefreshTokenRow> findByHashForUpdate(@Param("tokenHash") String tokenHash);

    /** 살아 있는 쿠폰 한 장을 무효화한다. 교체로 무효화하면 새 쿠폰 ID를 연결한다(로그아웃이면 null). */
    int revoke(@Param("tokenId") long tokenId,
            @Param("replacedByTokenId") Long replacedByTokenId,
            @Param("now") LocalDateTime now);

    /** 회원의 살아 있는 쿠폰을 전부 무효화한다 (재사용 감지, 탈퇴). 무효화한 장수를 돌려준다. */
    int revokeAllActiveByUser(@Param("userId") long userId, @Param("now") LocalDateTime now);
}