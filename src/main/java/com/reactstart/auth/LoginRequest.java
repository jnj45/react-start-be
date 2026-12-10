package com.reactstart.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * POST /auth/login 요청 본문 (프론트 LoginRequest)
 *
 * [Bean Validation] 필드에 @NotBlank 같은 제약을 붙이고 컨트롤러에서 @Valid 로 검사한다.
 *   어기면 컨트롤러 메서드가 실행되지 않고 400 { message: "아이디를 입력하세요." } (GlobalExceptionHandler).
 *   이렇게 "형식" 검증은 요청 record에, 업무 규칙(날짜 비교, 상태 확인 등)은 서비스에 둔다.
 *
 * @param trustedDeviceToken 이 브라우저가 "30일간 OTP 생략"으로 등록돼 있으면 그 토큰 (없으면 null)
 */
public record LoginRequest(
		@NotBlank(message = "아이디를 입력하세요.") String userId,
		@NotBlank(message = "비밀번호를 입력하세요.") String password,
		String trustedDeviceToken) {
}
