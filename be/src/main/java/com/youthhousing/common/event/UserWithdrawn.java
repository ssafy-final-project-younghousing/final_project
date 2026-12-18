package com.youthhousing.common.event;

/**
 * 회원 탈퇴 이벤트. Auth가 탈퇴 트랜잭션 안에서 발행하고, 각 기능이 받아 자기 데이터를 정리한다
 * (auth-erd.md "탈퇴", 보안 문서 1.1). 기능 사이에 Auth 의존이 생기지 않도록 common에 둔다.
 */
public record UserWithdrawn(long userId) {
}
