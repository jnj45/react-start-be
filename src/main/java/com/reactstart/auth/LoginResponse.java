package com.reactstart.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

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
 *   응답 필드는 API 문서에 자동으로 필수 표시되므로(common/config/OpenApiConfig), 빠질 수 있는 필드는 requiredMode = NOT_REQUIRED 로 적는다.
 * @Schema 설명은 LoginRequest 참고.
 */
@Schema(description = "로그인 결과. status에 따라 채워지는 필드가 다르고, 값이 없는 필드는 JSON에서 빠진다")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LoginResponse(
		@Schema(description = "OK: 로그인 완료 / OTP_REQUIRED: OTP 입력 필요 / OTP_SETUP_REQUIRED: OTP 앱 등록 후 입력",
				allowableValues = {"OK", "OTP_REQUIRED", "OTP_SETUP_REQUIRED"},
				requiredMode = Schema.RequiredMode.REQUIRED)
		String status,
		@Schema(description = "[OK] JWT 액세스 토큰 (8시간). 이후 요청 헤더에 Authorization: Bearer <토큰>", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
		String accessToken,
		@Schema(description = "[OK] 로그인 사용자", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
		AuthUser user,
		@Schema(description = "[OK] 신뢰 기기 토큰 (OTP 인증 때 rememberDevice=true였으면). 다음 로그인 요청에 보낸다", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
		String trustedDeviceToken,
		@Schema(description = "[OTP_REQUIRED, OTP_SETUP_REQUIRED] OTP 단계 임시 토큰. POST /auth/otp/verify 에 보낸다 (5분 유효)", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
		String otpToken,
		@Schema(description = "[OTP_SETUP_REQUIRED] OTP 앱 등록 정보", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
		OtpSetup setup) {

	/** OTP 앱 등록 정보: QR 코드 내용(otpauthUrl)과, QR 스캔이 안 될 때 직접 입력할 키(secret) */
	public record OtpSetup(
			@Schema(description = "QR 코드로 보여 줄 otpauth:// URL") String otpauthUrl,
			@Schema(description = "QR 스캔이 안 될 때 OTP 앱에 직접 입력할 키") String secret) {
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
