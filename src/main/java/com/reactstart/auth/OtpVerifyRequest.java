package com.reactstart.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * POST /auth/otp/verify 요청 본문 (프론트 OtpVerifyRequest). Bean Validation·@Schema 설명은 LoginRequest 참고.
 *
 * @param otpToken       로그인 1단계에서 받은 임시 토큰
 * @param rememberDevice true면 신뢰 기기 토큰을 발급해 30일간 OTP를 생략
 */
public record OtpVerifyRequest(
		@Schema(description = "로그인 1단계 응답의 otpToken")
		@NotBlank(message = "인증 정보가 없습니다. 다시 로그인하세요.") String otpToken,
		@Schema(description = "OTP 앱에 표시된 6자리 인증번호", example = "123456")
		@NotBlank(message = "인증번호를 입력하세요.")
		@Pattern(regexp = "\\d{6}", message = "인증번호 6자리 숫자를 입력하세요.") String code,
		@Schema(description = "true면 이 브라우저를 30일간 OTP 생략 기기로 등록 (응답에 trustedDeviceToken)")
		boolean rememberDevice) {
}
