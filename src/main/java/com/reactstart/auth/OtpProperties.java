package com.reactstart.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 app.otp.* 설정값 (@ConfigurationProperties 설명은 common/security/JwtProperties 참고)
 *
 * @param issuer           OTP 앱에 표시되는 서비스 이름
 * @param challengeTtl     비밀번호 통과 후 6자리 입력까지 허용 시간
 * @param maxAttempts      6자리를 틀릴 수 있는 횟수 (넘으면 처음부터 다시 로그인)
 * @param trustedDeviceTtl "OTP 생략" 신뢰 기기 유효기간
 */
@ConfigurationProperties("app.otp")
public record OtpProperties(String issuer, Duration challengeTtl, int maxAttempts, Duration trustedDeviceTtl) {
}
