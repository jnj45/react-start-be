package com.reactstart.common.security;

import com.reactstart.common.error.ApiException;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * {@code @CurrentUser LoginUser} 파라미터에 현재 로그인 사용자를 넣는다 (WebConfig에서 등록).
 *
 * [Spring Security] 요청이 컨트롤러에 오기 전에 보안 필터가 Bearer 토큰(JWT)을 검증하고,
 *   결과(Authentication)를 SecurityContextHolder에 넣어 둔다. 여기서는 그것을 꺼내 LoginUser로 바꾼다.
 */
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return parameter.hasParameterAnnotation(CurrentUser.class)
				&& parameter.getParameterType().equals(LoginUser.class);
	}

	@Override
	public LoginUser resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
			NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		// instanceof 패턴 매칭: 타입 확인과 형변환을 한 번에 (Jwt jwt 변수가 바로 생긴다)
		if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
			return LoginUser.from(jwt);
		}
		// SecurityConfig에서 permitAll 로 연 API에 @CurrentUser를 쓴 경우
		throw ApiException.unauthorized("인증이 만료되었습니다.");
	}
}
