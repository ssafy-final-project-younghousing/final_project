package com.youthhousing.auth.token;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.youthhousing.auth.persistence.UserMapper;
import com.youthhousing.auth.persistence.UserRow;
import java.util.Optional;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class BearerTokenAuthUserResolverTest {

    AccessTokenProvider provider = AccessTokenProviderTest.provider(Instant.now());
    UserMapper users = mock(UserMapper.class);
    BearerTokenAuthUserResolver resolver = new BearerTokenAuthUserResolver(provider, users);

    @Test
    void withdrawnUserCannotReuseToken() {
        String token = provider.issue(7L).token();
        assertThat(resolver.resolve(withAuthorization("Bearer " + token))).isEmpty();
    }

    static MockHttpServletRequest withAuthorization(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (value != null) {
            request.addHeader("Authorization", value);
        }
        return request;
    }

    @Test
    void Bearer_토큰의_사용자를_돌려준다_스킴_대소문자_무시() {
        when(users.findActiveById(7L)).thenReturn(Optional.of(mock(UserRow.class)));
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