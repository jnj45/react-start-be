package com.reactstart.common.security;

import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 보안 설정 (Spring Security)
 *
 * [동작 흐름]
 *   1. 로그인 API(/auth/login, /auth/otp/verify)는 누구나 호출 가능 → 성공하면 JWT 액세스 토큰 발급 (AuthService)
 *   2. 프론트는 이후 모든 요청에 "Authorization: Bearer <토큰>" 헤더를 붙인다 (프론트 shared/api/client.ts)
 *   3. 보안 필터가 토큰의 서명·만료·발급자를 검증 → 통과하면 컨트롤러 실행, 실패하면 401 { message }
 *   → 서버는 로그인 상태(세션)를 저장하지 않는다 (STATELESS). 서버를 여러 대로 늘려도 그대로 동작
 *
 * [JWT] 사용자ID·권한을 담은 JSON에 서버 비밀키로 서명한 문자열. 비밀키 없이는 위조할 수 없지만
 *   내용은 누구나 읽을 수 있으므로 비밀번호 같은 민감정보는 넣지 않는다.
 *   로그아웃해도 토큰 자체는 만료 시각까지 유효하다 → 유효시간을 짧게(app.jwt.expiration) 둔다.
 *
 * [SecurityFilterChain] 요청마다 실행되는 보안 필터 묶음을 정의. HttpSecurity 빌더에 람다로 설정한다.
 */
@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, JsonSecurityErrorHandler errorHandler) throws Exception {
		http
				// CSRF 방어는 쿠키 세션 방식용. 토큰을 헤더로 보내는 API 서버는 끈다
				.csrf(csrf -> csrf.disable())
				// 브라우저 기본 로그인 창·폼 로그인·세션 로그아웃은 쓰지 않는다 (로그인은 AuthController)
				.httpBasic(basic -> basic.disable())
				.formLogin(form -> form.disable())
				.logout(logout -> logout.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				// URL별 접근 규칙: 위에서부터 순서대로 비교해 처음 맞는 규칙 적용
				// (경로에 context-path /api 는 붙이지 않는다)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/auth/login", "/auth/otp/verify", "/auth/logout").permitAll()
						.requestMatchers("/actuator/health", "/actuator/health/**", "/error").permitAll()
						// API 문서 (OpenApiConfig). 운영에서는 문서 자체를 끈다 (application-prod.yml)
						.requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
						// 관리자 전용 API가 생기면 예) .requestMatchers("/system/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				// Bearer 토큰(JWT) 검증. 토큰의 role claim → 권한 ROLE_ADMIN / ROLE_USER
				.oauth2ResourceServer(oauth -> oauth
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
						.authenticationEntryPoint(errorHandler)
						.accessDeniedHandler(errorHandler))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(errorHandler)
						.accessDeniedHandler(errorHandler));
		return http.build();
	}

	/** JWT 서명 키 (HMAC-SHA256). 발급(JwtEncoder)과 검증(JwtDecoder)에 같은 키를 쓴다 */
	@Bean
	public SecretKey jwtSecretKey(JwtProperties properties) {
		byte[] key = Base64.getDecoder().decode(properties.secret());
		if (key.length < 32) {
			throw new IllegalStateException("app.jwt.secret 은 Base64로 32바이트(256비트) 이상이어야 합니다.");
		}
		return new SecretKeySpec(key, "HmacSHA256");
	}

	@Bean
	public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
	}

	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, JwtProperties properties) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
		// 기본 검증(만료시각 등) + 발급자(iss)가 우리 서버인지 확인
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
		return decoder;
	}

	/**
	 * 비밀번호 해시. DB에는 "{bcrypt}$2a$10$..." 형태로 저장되고, 앞의 {bcrypt}로 알고리즘을 구분한다
	 * → 나중에 더 강한 알고리즘으로 바꿔도 기존 비밀번호를 그대로 검증할 수 있다.
	 */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	private JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName(LoginUser.CLAIM_ROLE);
		authorities.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}
}
