package com.reactstart.auth;

/**
 * user_otp 조회 결과
 *
 * @param secret        등록 완료된 비밀키. null = 아직 미등록
 * @param lastStep      마지막으로 사용한 step (같은 코드 재사용 방지)
 * @param pendingSecret 등록 대기 중 비밀키 (QR을 보여 줬지만 6자리 확인 전)
 */
public record UserOtp(String userId, String secret, long lastStep, String pendingSecret) {

	public boolean isRegistered() {
		return secret != null;
	}
}
