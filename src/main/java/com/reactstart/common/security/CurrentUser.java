package com.reactstart.common.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러 메서드 파라미터에 붙이면 현재 로그인 사용자(LoginUser)를 넣어 준다.
 *
 * 사용 예) {@code @GetMapping("/favorites") public List<String> favorites(@CurrentUser LoginUser user)}
 *
 * [어노테이션 선언] @interface 로 직접 만든 표시(annotation). 그 자체는 아무 일도 하지 않고,
 *   CurrentUserArgumentResolver가 이 표시가 붙은 파라미터를 찾아 값을 채운다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}
