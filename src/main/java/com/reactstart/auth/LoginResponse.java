package com.reactstart.auth;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * POST /auth/login, /auth/otp/verify 응답 (프론트 LoginResponse = AuthSuccess | OtpChallenge)
 *
 * status 값에 따라 채워지는 필드가 다르다.
 *   OK                 : accessToken, user, (trustedDeviceToken)
 *   OTP_REQUIRED       : otpToken
 *   OTP_SETUP_REQUIRED : otpToken, setup
 * 직접 생성자를 부르지 말고 아래 정적 메서드(ok, otpRequired, otpSetupRequired)로 만든다.
 *
 * [@JsonInclude(NON_NULL)] null 인 필드는 JSON에서 아예 빼서, 프론트 타입처럼 상황별로 필요한 필드만 보낸다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LoginResponse(
		String status,
		String accessToken,
		AuthUser user,
		String trustedDeviceToken,
		String otpToken,
		OtpSetup setup) {

	/** OTP 앱 등록 정보: QR 코드 내용(otpauthUrl)과, QR 스캔이 안 될 때 직접 입력할 키(secret) */
	public record OtpSetup(String otpauthUrl, String secret) {
	}

	public static LoginResponse ok(String accessToken, AuthUser user, String trustedDeviceToken) {
		return new LoginResponse("OK", accessToken, user, trustedDeviceToken, null, null);
	}

	public static LoginResponse otpRequired(String otpToken) {
		return new LoginResponse("OTP_REQUIRED", null, null, null, otpToken, null);
	}

	public static LoginResponse otpSetupRequired(String otpToken, OtpSetup setup) {
		return new LoginResponse("OTP_SETUP_REQUIRED", null, null, null, otpToken, setup);
	}
}
