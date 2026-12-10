package com.reactstart.common.security;

import java.time.Clock;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * JWT 액세스 토큰 발급. 검증은 SecurityConfig의 JwtDecoder가 보안 필터에서 자동으로 한다.
 *
 * 토큰 내용(claim): iss(발급자), sub(사용자ID), iat/exp(발급·만료 시각), role, name, dept
 */
@Component
public class JwtTokenProvider {

	private final JwtEncoder jwtEncoder;
	private final JwtProperties properties;
	private final Clock clock;

	public JwtTokenProvider(JwtEncoder jwtEncoder, JwtProperties properties, Clock clock) {
		this.jwtEncoder = jwtEncoder;
		this.properties = properties;
		this.clock = clock;
	}

	public String issue(LoginUser user) {
		Instant now = clock.instant();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(properties.issuer())
				.subject(user.userId())
				.issuedAt(now)
				.expiresAt(now.plus(properties.expiration()))
				.claim(LoginUser.CLAIM_ROLE, user.role())
				.claim(LoginUser.CLAIM_NAME, user.userName())
				.claim(LoginUser.CLAIM_DEPT, user.deptName())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}
}
