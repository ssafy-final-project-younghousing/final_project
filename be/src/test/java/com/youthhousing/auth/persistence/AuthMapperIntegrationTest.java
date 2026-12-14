package com.youthhousing.auth.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.youthhousing.MySqlTestcontainersConfiguration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 MySQL 8.4(Testcontainers)에 V300을 적용하고 users·refresh_token SQL을 검증한다.
 * Docker Desktop이 실행 중이어야 한다. 각 테스트는 끝나면 롤백된다.
 */
@SpringBootTest
@Import(MySqlTestcontainersConfiguration.class)
@Transactional
class AuthMapperIntegrationTest {

    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 3, 0, 0, 123_456_000);

    @Autowired
    UserMapper userMapper;

    @Autowired
    RefreshTokenMapper refreshTokenMapper;

    @Autowired
    JdbcTemplate jdbc;

    UserRow newUser(String kakaoId) {
        UserRow user = new UserRow(null, "KAKAO", kakaoId, "청년", null, NOW, null, NOW, NOW);
        userMapper.insert(user);
        return user;
    }

    @Test
    void 가입한_사용자를_카카오_회원번호로_찾는다() {
        UserRow user = newUser("4012");

        assertThat(user.getUserId()).isPositive();
        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).get()
                .extracting("userId", "nickname", "lastLoginAt").containsExactly(user.getUserId(), "청년", NOW);
        assertThat(userMapper.findActiveByProvider("KAKAO", "9999")).isEmpty();
    }

    @Test
    void 같은_카카오_계정은_두_번_가입할_수_없다() {
        newUser("4012");

        assertThatThrownBy(() -> newUser("4012")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void 탈퇴로_회원번호를_지우면_같은_카카오_계정으로_새로_가입할_수_있다() {
        UserRow old = newUser("4012");
        jdbc.update("UPDATE users SET provider_user_id = NULL, deleted_at = ? WHERE user_id = ?", NOW, old.getUserId());

        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).isEmpty();
        assertThat(newUser("4012").getUserId()).isNotEqualTo(old.getUserId());
    }

    @Test
    void 로그인_갱신은_프로필과_시각을_바꾼다() {
        UserRow user = newUser("4012");
        LocalDateTime later = NOW.plusDays(1);

        assertThat(userMapper.updateLogin(user.getUserId(), "새닉네임", "https://k.kakaocdn.net/p.jpg", later)).isEqualTo(1);

        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).get()
                .extracting("nickname", "profileImageUrl", "lastLoginAt", "updatedAt", "createdAt")
                .containsExactly("새닉네임", "https://k.kakaocdn.net/p.jpg", later, later, NOW);
    }

    @Test
    void Refresh_토큰을_저장하고_해시는_중복될_수_없다() {
        long userId = newUser("4012").getUserId();
        String hash = "a".repeat(64);
        RefreshTokenRow token = new RefreshTokenRow(null, userId, hash, "1b4e9a51-0f0e-4c55-9a51-0f0e6c1d2b3a",
                NOW.plusDays(14), null, null, NOW);

        refreshTokenMapper.insert(token);

        assertThat(token.getTokenId()).isPositive();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM refresh_token WHERE user_id = ? AND revoked_at IS NULL",
                Integer.class, userId)).isEqualTo(1);
        assertThatThrownBy(() -> refreshTokenMapper.insert(new RefreshTokenRow(null, userId, hash,
                "2b4e9a51-0f0e-4c55-9a51-0f0e6c1d2b3a", NOW.plusDays(14), null, null, NOW)))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
