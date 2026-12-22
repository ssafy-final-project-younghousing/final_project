package com.youthhousing.auth.token;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.auth.config.AuthProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class RefreshTokenCookiesTest {

    RefreshTokenCookies cookies = new RefreshTokenCookies(
            new AuthProperties(null, new AuthProperties.RefreshToken(Duration.ofDays(14), true),
                new AuthProperties.Kakao("test", "", null, null, null, null, null)));

    @Test
    void 발급_쿠키는_14일_HttpOnly_Secure_SameSite_Lax이고_auth_경로에만_실린다() {
        String header = cookies.issue("abc").toString();

        assertThat(header).startsWith("refresh_token=abc")
                .contains("Path=/api/auth", "Max-Age=1209600", "HttpOnly", "Secure", "SameSite=Lax");
    }

    @Test
    void 삭제_쿠키는_값이_비고_Max_Age_0이며_같은_경로다() {
        String header = cookies.clear().toString();

        assertThat(header).startsWith("refresh_token=;")
                .contains("Path=/api/auth", "Max-Age=0", "HttpOnly");
    }
}