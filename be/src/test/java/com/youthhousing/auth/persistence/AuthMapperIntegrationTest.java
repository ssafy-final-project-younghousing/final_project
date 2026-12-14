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
    void 로그인_갱신은_프로필과_시각을_바꾼다() {
        UserRow user = newUser("4012");
        LocalDateTime later = NOW.plusDays(1);

        assertThat(userMapper.updateLogin(user.getUserId(), "새닉네임", null, later)).isEqualTo(1);

        assertThat(userMapper.findActiveByProvider("KAKAO", "4012")).get()
                .extracting("nickname", "lastLoginAt", "createdAt")
                .containsExactly("새닉네임", later, NOW);
    }

    @Test
    void Refresh_토큰을_저장하면_번호가_채워진다() {
        long userId = newUser("4012").getUserId();
        RefreshTokenRow token = new RefreshTokenRow(null, userId, "a".repeat(64),
                "1b4e9a51-0f0e-4c55-9a51-0f0e6c1d2b3a", NOW.plusDays(14), null, null, NOW);

        refreshTokenMapper.insert(token);

        assertThat(token.getTokenId()).isPositive();
    }
}