package com.youthhousing.auth.token;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class BearerTokenAuthUserResolverTest {

    AccessTokenProvider provider = AccessTokenProviderTest.provider(Instant.now());
    BearerTokenAuthUserResolver resolver = new BearerTokenAuthUserResolver(provider);

    static MockHttpServletRequest withAuthorization(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (value != null) {
            request.addHeader("Authorization", value);
        }
        return request;
    }

    @Test
    void Bearer_토큰의_사용자를_돌려준다_스킴_대소문자_무시() {
        String token = provider.issue(7L).token();

        assertThat(resolver.resolve(withAuthorization("Bearer " + token))).contains(7L);
        assertThat(resolver.resolve(withAuthorization("bearer " + token))).contains(7L);
    }

    @Test
    void 헤더가_없거나_Bearer가_아니거나_토큰이_틀리면_empty() {
        assertThat(resolver.resolve(withAuthorization(null))).isEmpty();
        assertThat(resolver.resolve(withAuthorization("Basic dXNlcjpwdw=="))).isEmpty();
        assertThat(resolver.resolve(withAuthorization("Bearer "))).isEmpty();
        assertThat(resolver.resolve(withAuthorization("Bearer abc.def.ghi"))).isEmpty();
    }
}
