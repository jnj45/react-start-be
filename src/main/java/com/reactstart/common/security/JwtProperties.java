package com.reactstart.common.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 app.jwt.* 설정값.
 *
 * [@ConfigurationProperties] 설정 파일의 prefix 아래 값을 record 필드에 자동으로 넣어 준다.
 *   app.jwt.secret → secret, app.jwt.expiration: 8h → Duration 8시간 (단위 접미사 s, m, h, d 사용 가능)
 *   @Value("${...}")로 하나씩 읽는 것보다 타입이 안전하고, 관련 설정을 한 곳에 모을 수 있다.
 *
 * @param secret     HMAC-SHA256 서명 키 (Base64, 32바이트 이상)
 * @param issuer     토큰 발급자(iss). 검증 시 같은 값인지 확인
 * @param expiration 액세스 토큰 유효시간
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, String issuer, Duration expiration) {

	/** 컴팩트 생성자: record 값이 채워질 때 검증. 설정이 빠졌으면 서버가 아예 뜨지 않게 해서 바로 알 수 있게 한다 */
	public JwtProperties {
		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException(
					"app.jwt.secret 이 비어 있습니다. application-local.yml 또는 환경변수 JWT_SECRET 에 Base64 키를 설정하세요.");
		}
	}
}
