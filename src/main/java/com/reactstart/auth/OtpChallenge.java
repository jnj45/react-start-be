package com.reactstart.auth;

/**
 * otp_challenge 조회 결과 (비밀번호 통과 후 진행 중인 OTP 인증)
 *
 * @param setupSecret 등록 중이면 그 비밀키, 이미 등록된 사용자면 null
 * @param attempts    지금까지 틀린 횟수
 * @param expired     유효시간이 지났는지 (DB 시각 기준으로 SQL에서 계산)
 */
public record OtpChallenge(String otpToken, String userId, String setupSecret, int attempts, boolean expired) {
}
