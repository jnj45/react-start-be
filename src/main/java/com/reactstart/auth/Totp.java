package com.reactstart.auth;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.OptionalInt;
import java.util.OptionalLong;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * TOTP(시간 기반 일회용 비밀번호, RFC 6238) — Google Authenticator 방식. 프론트 목(mocks/lib/totp.ts)과 같은 규칙.
 *
 * 원리: 서버와 OTP 앱이 같은 "비밀키"를 나눠 갖고, 현재 시각을 30초 단위로 나눈 값(step)을
 *   HMAC-SHA1로 계산해 6자리 숫자를 만든다. 둘이 같은 숫자를 만들면 인증 성공.
 * 비밀키는 Base32 문자열(A~Z, 2~7)로 주고받는다 (QR 코드·수동 입력용).
 */
@Component
public class Totp {

	private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
	private static final int PERIOD_SEC = 30;
	private static final int DIGITS = 6;
	/** 시계 차이 진단 범위: ±20 step = ±10분 */
	private static final int DRIFT_MAX_STEPS = 20;

	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	public Totp(Clock clock) {
		this.clock = clock;
	}

	/** 새 비밀키 (20바이트 = 160비트, Base32 32자) */
	public String generateSecret() {
		byte[] bytes = new byte[20];
		random.nextBytes(bytes);
		return base32Encode(bytes);
	}

	/** OTP 앱 등록용 URI. 프론트가 이 문자열을 QR 코드로 보여 주면 앱이 스캔해서 계정을 추가한다 */
	public String otpauthUrl(String issuer, String account, String secret) {
		String label = encode(issuer + ":" + account);
		return "otpauth://totp/" + label
				+ "?secret=" + secret
				+ "&issuer=" + encode(issuer)
				+ "&algorithm=SHA1&digits=" + DIGITS + "&period=" + PERIOD_SEC;
	}

	/**
	 * 코드 검증. 휴대폰과 서버의 시계 차이를 고려해 앞뒤 1 step(±30초)까지 허용한다.
	 * lastUsedStep 이하의 step은 거부 → 이미 사용한 코드를 다시 쓰는 것(재사용 공격) 방지.
	 *
	 * @return 성공하면 사용한 step, 실패하면 비어 있는 값
	 *         [OptionalLong] "값이 없을 수도 있음"을 타입으로 표현 (null 대신). isPresent()/getAsLong()으로 꺼낸다
	 */
	public OptionalLong verify(String secret, String code, long lastUsedStep) {
		long now = currentStep();
		for (long step = now - 1; step <= now + 1; step++) {
			if (step > lastUsedStep && matches(secret, step, code)) {
				return OptionalLong.of(step);
			}
		}
		return OptionalLong.empty();
	}

	/**
	 * 진단용: 허용 범위(±30초) 밖이지만 ±10분 안에서 일치하는 step이 있는지 찾는다.
	 * 찾으면 "휴대폰 시각 - 서버 시각"(초, 대략)을 돌려준다 → 비밀키는 맞고 시계만 틀린 경우 안내 문구용 (로그인은 불가).
	 */
	public OptionalInt findClockDriftSeconds(String secret, String code) {
		long now = currentStep();
		for (int d = 2; d <= DRIFT_MAX_STEPS; d++) {
			if (matches(secret, now + d, code)) {
				return OptionalInt.of(d * PERIOD_SEC);
			}
			if (matches(secret, now - d, code)) {
				return OptionalInt.of(-d * PERIOD_SEC);
			}
		}
		return OptionalInt.empty();
	}

	private long currentStep() {
		return clock.millis() / 1000 / PERIOD_SEC;
	}

	/** 비교 시간이 일치 여부와 무관하게 같도록 MessageDigest.isEqual 사용 (타이밍 공격 방지) */
	private static boolean matches(String secret, long step, String code) {
		byte[] expected = codeAt(secret, step).getBytes(StandardCharsets.US_ASCII);
		return MessageDigest.isEqual(expected, code.getBytes(StandardCharsets.US_ASCII));
	}

	/** 특정 step의 6자리 코드 계산 (RFC 4226 HOTP) */
	static String codeAt(String secret, long step) {
		try {
			Mac mac = Mac.getInstance("HmacSHA1");
			mac.init(new SecretKeySpec(base32Decode(secret), "HmacSHA1"));
			// step을 8바이트 big-endian 숫자로
			byte[] hmac = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
			// dynamic truncation: 마지막 바이트 하위 4비트가 가리키는 위치에서 4바이트를 꺼낸다
			int offset = hmac[hmac.length - 1] & 0x0f;
			int binary = ((hmac[offset] & 0x7f) << 24)
					| ((hmac[offset + 1] & 0xff) << 16)
					| ((hmac[offset + 2] & 0xff) << 8)
					| (hmac[offset + 3] & 0xff);
			return String.format("%0" + DIGITS + "d", binary % 1_000_000);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("TOTP 계산 실패", e);
		}
	}

	static String base32Encode(byte[] bytes) {
		StringBuilder out = new StringBuilder();
		int value = 0;
		int bits = 0;
		for (byte b : bytes) {
			value = (value << 8) | (b & 0xff);
			bits += 8;
			while (bits >= 5) {
				out.append(BASE32.charAt((value >>> (bits - 5)) & 31));
				bits -= 5;
			}
		}
		if (bits > 0) {
			out.append(BASE32.charAt((value << (5 - bits)) & 31));
		}
		return out.toString();
	}

	static byte[] base32Decode(String text) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		int value = 0;
		int bits = 0;
		for (char ch : text.toUpperCase().toCharArray()) {
			int index = BASE32.indexOf(ch);
			if (index < 0) {
				continue; // 공백·하이픈 등은 무시
			}
			value = (value << 5) | index;
			bits += 5;
			if (bits >= 8) {
				out.write((value >>> (bits - 8)) & 0xff);
				bits -= 8;
			}
		}
		return out.toByteArray();
	}

	/** encodeURIComponent와 같게: 공백을 + 대신 %20 */
	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
	}
}
