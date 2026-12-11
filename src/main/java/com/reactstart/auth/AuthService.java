package com.reactstart.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;
import com.reactstart.auth.LoginResponse.OtpSetup;
import com.reactstart.common.error.ApiException;
import com.reactstart.common.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로그인·구글 OTP 2차 인증 (프론트 mocks/handlers/auth.ts와 같은 규칙)
 *
 * [로그인 흐름]
 *   POST /auth/login (아이디·비밀번호)
 *     → OK                 : OTP 미사용자, 또는 유효한 신뢰 기기 → JWT 발급
 *     → OTP_REQUIRED       : OTP 등록 사용자 → 5분짜리 otpToken 발급, 6자리 입력 대기
 *     → OTP_SETUP_REQUIRED : OTP 미등록 → QR(비밀키) + otpToken. 등록이 끝날 때까지 같은 비밀키를 계속 보여 준다
 *   POST /auth/otp/verify (otpToken·6자리)
 *     → 맞으면 OK + JWT (등록 중이었다면 이때 비밀키를 정식 등록), "30일간 생략"이면 신뢰 기기 토큰도 발급
 *     → 틀리면 401 (남은 횟수 안내). 5번 틀리거나 5분이 지나면 410 → 화면은 처음부터 다시 로그인
 *
 * [Spring 핵심]
 * - @Service: 업무 로직 클래스를 Bean으로 등록 (@Component와 같고, 역할을 이름으로 표시)
 * - 생성자 주입: 필요한 Bean(매퍼, 암호화기 등)을 생성자 파라미터로 받는다. Spring이 알아서 넣어 준다.
 *   필드는 final 로 두어 바뀌지 않게 한다.
 * - @Transactional: 메서드 안의 DB 작업을 하나의 트랜잭션으로 묶는다. 정상 종료 → 커밋,
 *   RuntimeException 발생 → 전부 롤백. (트랜잭션은 서비스 메서드에 건다. 컨트롤러·매퍼에는 걸지 않는다)
 */
@Service
public class AuthService {

	private final AuthMapper authMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenProvider tokenProvider;
	private final Totp totp;
	private final OtpProperties otpProperties;
	private final SecureRandom random = new SecureRandom();
	/** 없는 아이디일 때도 비밀번호 비교 시간을 들여, 응답 시간 차이로 아이디 존재 여부를 알 수 없게 한다 */
	private final String dummyPasswordHash;

	public AuthService(AuthMapper authMapper, PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider,
			Totp totp, OtpProperties otpProperties) {
		this.authMapper = authMapper;
		this.passwordEncoder = passwordEncoder;
		this.tokenProvider = tokenProvider;
		this.totp = totp;
		this.otpProperties = otpProperties;
		this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	@Transactional
	public LoginResponse login(LoginRequest request) {
		UserAccount user = authMapper.findUser(request.userId());
		String hash = user != null ? user.password() : dummyPasswordHash;
		boolean passwordOk = passwordEncoder.matches(request.password(), hash);
		if (user == null || !passwordOk) {
			throw ApiException.unauthorized("아이디 또는 비밀번호가 올바르지 않습니다.");
		}
		if (!user.otpEnabled() || isTrustedDevice(user.userId(), request.trustedDeviceToken())) {
			return success(user, null);
		}

		// 미등록 사용자: 등록이 끝날 때까지 같은 비밀키(=같은 QR)를 계속 보여 준다.
		// 로그인할 때마다 새 키를 만들면, 앞서 스캔한 앱 항목과 화면의 QR이 달라져 인증번호가 계속 틀리게 된다.
		UserOtp userOtp = authMapper.findUserOtp(user.userId());
		String setupSecret = null;
		if (userOtp == null || !userOtp.isRegistered()) {
			setupSecret = userOtp != null && userOtp.pendingSecret() != null ? userOtp.pendingSecret() : totp.generateSecret();
			authMapper.savePendingSecret(user.userId(), setupSecret);
		}

		authMapper.deleteExpiredOtpChallenges();
		String otpToken = UUID.randomUUID().toString();
		authMapper.insertOtpChallenge(otpToken, user.userId(), setupSecret, otpProperties.challengeTtl().toSeconds());

		if (setupSecret != null) {
			String url = totp.otpauthUrl(otpProperties.issuer(), user.userId(), setupSecret);
			return LoginResponse.otpSetupRequired(otpToken, new OtpSetup(url, setupSecret));
		}
		return LoginResponse.otpRequired(otpToken);
	}

	/**
	 * noRollbackFor: 인증번호가 틀려서 ApiException을 던질 때도 "틀린 횟수 증가"는 커밋해야 하므로
	 * 이 예외로는 롤백하지 않게 한다. (기본값이면 예외와 함께 횟수 증가도 취소되어 무제한으로 시도할 수 있게 된다)
	 */
	@Transactional(noRollbackFor = ApiException.class)
	public LoginResponse verifyOtp(OtpVerifyRequest request) {
		OtpChallenge challenge = authMapper.findOtpChallengeForUpdate(request.otpToken());
		UserAccount user = challenge == null ? null : authMapper.findUser(challenge.userId());
		if (challenge == null || challenge.expired() || user == null) {
			authMapper.deleteOtpChallenge(request.otpToken());
			// 410 Gone: 이 인증 절차는 더 이상 유효하지 않음 → 화면은 처음부터 다시 로그인
			throw ApiException.gone("인증 시간이 만료되었습니다. 다시 로그인하세요.");
		}

		UserOtp userOtp = authMapper.findUserOtp(user.userId());
		String secret = challenge.setupSecret() != null ? challenge.setupSecret()
				: userOtp != null ? userOtp.secret() : null;
		long lastStep = userOtp != null ? userOtp.lastStep() : -1;

		OptionalLong step = secret == null ? OptionalLong.empty() : totp.verify(secret, request.code(), lastStep);
		// 비밀키 등록 + 사용한 step 기록. 0건이면 이미 사용한 코드(재사용) → 틀린 것으로 처리
		if (step.isEmpty() || authMapper.registerOtpSecret(user.userId(), secret, step.getAsLong()) == 0) {
			throw failAttempt(challenge, secret, request.code());
		}

		authMapper.deleteOtpChallenge(challenge.otpToken());
		String trustedDeviceToken = null;
		if (request.rememberDevice()) {
			trustedDeviceToken = newRandomToken();
			authMapper.insertTrustedDevice(sha256(trustedDeviceToken), user.userId(),
					otpProperties.trustedDeviceTtl().toSeconds());
		}
		return success(user, trustedDeviceToken);
	}

	/** GET /auth/me: 토큰의 사용자를 DB에서 다시 확인 (그 사이 사용 중지됐으면 401) */
	public AuthUser findMe(String userId) {
		UserAccount user = authMapper.findUser(userId);
		if (user == null) {
			throw ApiException.unauthorized("인증이 만료되었습니다.");
		}
		return user.toAuthUser();
	}

	private LoginResponse success(UserAccount user, String trustedDeviceToken) {
		String accessToken = tokenProvider.issue(user.toLoginUser());
		return LoginResponse.ok(accessToken, user.toAuthUser(), trustedDeviceToken);
	}

	private boolean isTrustedDevice(String userId, String token) {
		return token != null && !token.isBlank() && authMapper.countValidTrustedDevice(sha256(token), userId) > 0;
	}

	/** 틀린 횟수를 올리고 돌려줄 예외를 만든다 (호출한 쪽에서 throw) */
	private ApiException failAttempt(OtpChallenge challenge, String secret, String code) {
		int attempts = challenge.attempts() + 1;
		int left = otpProperties.maxAttempts() - attempts;
		if (left <= 0) {
			authMapper.deleteOtpChallenge(challenge.otpToken());
			return ApiException.gone("인증번호를 " + otpProperties.maxAttempts() + "회 잘못 입력했습니다. 다시 로그인하세요.");
		}
		authMapper.updateOtpAttempts(challenge.otpToken(), attempts);

		// 비밀키는 맞는데 시계만 어긋난 경우(±10분 안에서 일치)는 원인을 알려 준다
		OptionalInt drift = secret == null ? OptionalInt.empty() : totp.findClockDriftSeconds(secret, code);
		if (drift.isPresent()) {
			String direction = drift.getAsInt() > 0 ? "빠릅니다" : "느립니다";
			return ApiException.unauthorized("휴대폰 시각이 서버보다 약 " + Math.abs(drift.getAsInt()) + "초 " + direction
					+ ". 휴대폰과 PC의 시간을 자동 동기화로 맞춘 뒤 다시 입력하세요. (남은 횟수 " + left + "회)");
		}
		return ApiException.unauthorized("인증번호가 올바르지 않습니다. (남은 횟수 " + left + "회)");
	}

	/** 추측할 수 없는 임의 토큰 (32바이트, URL에 안전한 Base64) */
	private String newRandomToken() {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/** 신뢰 기기 토큰은 DB에 원문 대신 해시로 저장 → DB가 유출돼도 토큰을 그대로 쓸 수 없다 */
	private static String sha256(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
