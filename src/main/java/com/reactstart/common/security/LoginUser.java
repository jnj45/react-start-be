package com.reactstart.common.security;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * 현재 로그인 사용자 (JWT 액세스 토큰에 담긴 정보).
 * 컨트롤러 파라미터에 {@code @CurrentUser LoginUser user} 로 받는다 (CurrentUserArgumentResolver).
 *
 * 토큰은 로그인 시점의 이름·부서를 담고 있다. 토큰 유효시간(app.jwt.expiration) 안에서는 인사정보가 바뀌어도
 * 다음 로그인 전까지 이전 값이 쓰인다.
 */
public record LoginUser(String userId, String userName, String deptName, String role) {

	/** JWT claim 이름 (발급: JwtTokenProvider, 읽기: from) */
	static final String CLAIM_ROLE = "role";
	static final String CLAIM_NAME = "name";
	static final String CLAIM_DEPT = "dept";

	public static LoginUser from(Jwt jwt) {
		return new LoginUser(
				jwt.getSubject(),
				jwt.getClaimAsString(CLAIM_NAME),
				jwt.getClaimAsString(CLAIM_DEPT),
				jwt.getClaimAsString(CLAIM_ROLE));
	}

	public boolean isAdmin() {
		return "ADMIN".equals(role);
	}
}
