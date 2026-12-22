package com.youthhousing.auth.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.youthhousing.auth.config.AuthProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;

public class AccessTokenProviderTest {

    static final String SECRET = "test-secret-test-secret-test-secret-0123";
    static final Instant NOW = Instant.parse("2026-12-14T03:00:00Z");

    static AccessTokenProvider provider(String secret, String issuer, Duration ttl, Instant now) {
        AuthProperties properties = new AuthProperties(new AuthProperties.Jwt(secret, issuer, ttl), null,
            new AuthProperties.Kakao("test", "", null, null, null, null, null));
        return new AccessTokenProvider(properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    public static AccessTokenProvider provider(Instant now) {
        return provider(SECRET, "youth-housing", Duration.ofHours(1), now);
    }

    @Test
    void 발급한_토큰을_검증하면_sub의_사용자_ID가_나온다() {
        var issued = provider(NOW).issue(1024L);

        assertThat(issued.expiresInSeconds()).isEqualTo(3600);
        assertThat(provider(NOW.plusSeconds(3599)).verify(issued.token())).contains(1024L);
    }

    @Test
    void 만료_시각이_되면_무효() {
        var issued = provider(NOW).issue(1L);

        assertThat(provider(NOW.plusSeconds(3600)).verify(issued.token())).isEmpty();
    }

    @Test
    void 다른_키로_서명했거나_발급자가_다르면_무효() {
        var issued = provider(NOW).issue(1L);

        assertThat(provider("other-secret-other-secret-other-secret-0", "youth-housing", Duration.ofHours(1), NOW)
                .verify(issued.token())).isEmpty();
        assertThat(provider(SECRET, "someone-else", Duration.ofHours(1), NOW).verify(issued.token())).isEmpty();
    }

    @Test
    void 본문을_바꾸거나_alg_none이거나_형식이_틀리면_무효() {
        String[] parts = provider(NOW).issue(1L).token().split("\\.");
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String forgedPayload = enc.encodeToString("{\"sub\":\"2\",\"iss\":\"youth-housing\",\"exp\":9999999999}".getBytes());
        String noneHeader = enc.encodeToString("{\"alg\":\"none\"}".getBytes());

        AccessTokenProvider p = provider(NOW);
        assertThat(p.verify(parts[0] + "." + forgedPayload + "." + parts[2])).isEmpty();
        assertThat(p.verify(noneHeader + "." + forgedPayload + ".")).isEmpty();
        assertThat(p.verify("not-a-jwt")).isEmpty();
    }

    @Test
    void 비밀키가_32바이트보다_짧거나_TTL이_1시간을_넘으면_기동_실패() {
        assertThatThrownBy(() -> provider("short", "youth-housing", Duration.ofHours(1), NOW))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> provider(SECRET, "youth-housing", Duration.ofMinutes(61), NOW))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 비밀키가_없으면_임시_키로_동작한다() {
        AccessTokenProvider p = provider("", "youth-housing", Duration.ofHours(1), NOW);

        assertThat(p.verify(p.issue(5L).token())).contains(5L);
    }
}