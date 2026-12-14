package com.youthhousing.common.auth;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** {@link AuthUserId}가 붙은 Long 파라미터에 로그인 사용자 ID를 넣는다. */
public class AuthUserIdArgumentResolver implements HandlerMethodArgumentResolver {

    private final List<AuthUserResolver> authUserResolvers;

    /** @param authUserResolvers 시도할 순서대로 */
    public AuthUserIdArgumentResolver(List<AuthUserResolver> authUserResolvers) {
        this.authUserResolvers = List.copyOf(authUserResolvers);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthUserId.class)
                && Long.class.equals(parameter.getParameterType());
    }

    @Override
    public Long resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        return authUserResolvers.stream()
                .map(resolver -> resolver.resolve(request))
                .flatMap(Optional::stream)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REQUIRED));
    }
}
