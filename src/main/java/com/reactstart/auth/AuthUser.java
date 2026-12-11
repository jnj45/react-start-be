package com.reactstart.auth;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 로그인 사용자 정보 응답 (프론트 features/auth/types.ts 의 AuthUser). @Schema 설명은 LoginRequest 참고.
 *
 * @param role ADMIN / USER
 */
public record AuthUser(
		@Schema(description = "아이디", example = "user1") String userId,
		@Schema(description = "이름", example = "홍길동") String userName,
		@Schema(description = "권한", allowableValues = {"ADMIN", "USER"}) String role,
		@Schema(description = "부서명") String deptName) {
}
