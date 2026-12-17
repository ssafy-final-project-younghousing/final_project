package com.youthhousing.auth.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.youthhousing.MySqlTestcontainersConfiguration;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 MySQL 8.4(Testcontainers)에 V300을 적용하고 SQL을 검증한다. Docker 필요. 각 테스트는 끝나면 롤백.
 */
@SpringBootTest
@Import(MySqlTestcontainersConfiguration.class)
@Transactional
class AuthMapperIntegrationTest {

    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 3, 0);

    @Autowired
    UserMapper userMapper;

    @Autowired
    RefreshTokenMapper refreshTokenMapper;

    UserRow newUser(String kakaoId) {
        UserRow user = new UserRow(null, "KAKAO", kakaoId, "사용자", null, NOW, null, NOW, NOW);
        userMapper.insert(user);
        return user;
    }

    @Autowired
    JdbcTemplate jdbc;

    RefreshTokenRow newToken(long userId, String hash) {
        RefreshTokenRow token = new RefreshTokenRow(null, userId, hash, UUID.randomUUID().toString(),
                NOW.plusDays(14), null, null, NOW);
        refreshTokenMapper.insert(token);
        return token;
    }

    LocalDateTime revokedAt(long tokenId) {
        return jdbc.queryForObject("SELECT revoked_at FROM refresh_token WHERE token_id = ?",
                LocalDateTime.class, tokenId);
    }

    @Test
    void 가입하면_번호가_채워지고_카카오_회원번호로_찾을_수_있다() {
        UserRow user = newUser("4012");

        assertThat(user.getUserId()).isPositive();
        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).get()
                .extracting("userId", "nickname").containsExactly(user.getUserId(), "사용자");
        assertThat(userMapper.findActiveByProvider("KAKAO", "9999")).isEmpty();
    }

    @Test
    void 같은_카카오_계정은_두_번_가입할_수_없다() {
        newUser("4012");

        assertThatThrownBy(() -> newUser("4012")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void 로그인_갱신은_프로필_이미지와_시각을_바꾸고_닉네임은_두고_간다() {
        UserRow user = newUser("4012");
        LocalDateTime later = NOW.plusDays(1);

        assertThat(userMapper.updateLogin(user.getUserId(), null, later)).isEqualTo(1);

        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).get()
                .extracting("nickname", "profileImageUrl", "lastLoginAt", "createdAt")
                .containsExactly(user.getNickname(), null, later, NOW);
    }

    @Test
    void 닉네임을_바꾼다() {
        UserRow user = newUser("4012");
        LocalDateTime later = NOW.plusDays(1);

        assertThat(userMapper.updateNickname(user.getUserId(), "새닉네임", later)).isEqualTo(1);

        assertThat(userMapper.findActiveById(user.getUserId())).get()
                .extracting("nickname", "updatedAt").containsExactly("새닉네임", later);
    }

    @Test
    void 탈퇴하면_개인정보를_지우고_같은_카카오_계정으로_다시_가입할_수_있다() {
        UserRow user = newUser("4012");
        LocalDateTime later = NOW.plusDays(1);

        assertThat(userMapper.withdraw(user.getUserId(), "탈퇴한 사용자", later)).isEqualTo(1);
        assertThat(userMapper.withdraw(user.getUserId(), "탈퇴한 사용자", later)).isZero();

        assertThat(userMapper.findActiveById(user.getUserId())).isEmpty();
        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).isEmpty();
        assertThat(userMapper.updateNickname(user.getUserId(), "다시", later)).isZero();
        assertThat(newUser("4012").getUserId()).isNotEqualTo(user.getUserId());
    }

    @Test
    void Refresh_토큰을_저장하면_번호가_채워진다() {
        long userId = newUser("4012").getUserId();
        RefreshTokenRow token = new RefreshTokenRow(null, userId, "a".repeat(64),
                "1b4e9a51-0f0e-4c55-9a51-0f0e6c1d2b3a", NOW.plusDays(14), null, null, NOW);

        refreshTokenMapper.insert(token);

        assertThat(token.getTokenId()).isPositive();
    }

    @Test
    void 회원번호로_활성_회원을_찾고_탈퇴한_회원은_찾지_않는다() {
        UserRow active = newUser("4012");
        UserRow withdrawn = newUser("4013");
        // 조회 전에 탈퇴시킨다. 같은 트랜잭션에서 한 번 조회한 뒤 JdbcTemplate으로 바꾸면
        // MyBatis 1차 캐시가 옛 결과를 돌려주므로, 탈퇴 회원은 처음 조회할 때 이미 탈퇴 상태여야 한다.
        jdbc.update("UPDATE users SET provider_user_id = NULL, deleted_at = ? WHERE user_id = ?",
                NOW, withdrawn.getUserId());

        assertThat(userMapper.findActiveById(active.getUserId())).get()
                .extracting("providerUserId").isEqualTo("4012");
        assertThat(userMapper.findActiveById(withdrawn.getUserId())).isEmpty();
    }

    @Test
    void 쿠폰을_해시로_찾고_없는_해시는_empty() {
        long userId = newUser("4012").getUserId();
        RefreshTokenRow saved = newToken(userId, "a".repeat(64));

        assertThat(refreshTokenMapper.findByHashForUpdate("a".repeat(64))).get()
                .extracting("tokenId", "userId", "familyId", "revokedAt")
                .containsExactly(saved.getTokenId(), userId, saved.getFamilyId(), null);
        assertThat(refreshTokenMapper.findByHashForUpdate("b".repeat(64))).isEmpty();
    }

    @Test
    void 한_장_무효화는_교체된_쿠폰을_연결하고_이미_무효화된_쿠폰은_건드리지_않는다() {
        long userId = newUser("4012").getUserId();
        RefreshTokenRow oldToken = newToken(userId, "a".repeat(64));
        RefreshTokenRow newToken = newToken(userId, "b".repeat(64));

        assertThat(refreshTokenMapper.revoke(oldToken.getTokenId(), newToken.getTokenId(), NOW)).isEqualTo(1);
        assertThat(refreshTokenMapper.findByHashForUpdate("a".repeat(64))).get()
                .extracting("revokedAt", "replacedByTokenId").containsExactly(NOW, newToken.getTokenId());

        assertThat(refreshTokenMapper.revoke(oldToken.getTokenId(), null, NOW.plusHours(1))).isZero();
        assertThat(revokedAt(oldToken.getTokenId())).isEqualTo(NOW);
    }

    @Test
    void 회원_전체_무효화는_그_회원의_살아_있는_쿠폰만_무효화한다() {
        long me = newUser("4012").getUserId();
        long other = newUser("5555").getUserId();
        RefreshTokenRow alreadyRevoked = newToken(me, "a".repeat(64));
        refreshTokenMapper.revoke(alreadyRevoked.getTokenId(), null, NOW);
        RefreshTokenRow active1 = newToken(me, "b".repeat(64));
        RefreshTokenRow active2 = newToken(me, "c".repeat(64));
        RefreshTokenRow othersToken = newToken(other, "d".repeat(64));
        LocalDateTime later = NOW.plusHours(1);

        assertThat(refreshTokenMapper.revokeAllActiveByUser(me, later)).isEqualTo(2);

        assertThat(revokedAt(alreadyRevoked.getTokenId())).isEqualTo(NOW);   // 원래 무효화 시각 유지
        assertThat(revokedAt(active1.getTokenId())).isEqualTo(later);
        assertThat(revokedAt(active2.getTokenId())).isEqualTo(later);
        assertThat(revokedAt(othersToken.getTokenId())).isNull();             // 다른 회원 쿠폰은 그대로
    }
}