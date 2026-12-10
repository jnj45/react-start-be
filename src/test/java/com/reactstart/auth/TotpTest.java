package com.reactstart.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/**
 * TOTP 계산 단위 테스트 (DB·Spring 없이 실행). RFC 6238 부록 B의 SHA1 테스트 값 사용.
 *
 * [JUnit 5 + AssertJ]
 * - @Test 메서드 하나가 테스트 하나. ./gradlew test 또는 IntelliJ 메서드 옆 ▶ 로 실행
 * - assertThat(실제값).isEqualTo(기대값): 다르면 테스트 실패
 * - Clock.fixed(...)로 시각을 고정해 언제 실행해도 같은 결과가 나오게 한다 (WebConfig.clock 참고)
 */
class TotpTest {

	/** RFC 6238 테스트 비밀키 "12345678901234567890"(ASCII)의 Base32 */
	private static final String RFC_SECRET =
			Totp.base32Encode("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

	private static Totp totpAt(long epochSecond) {
		return new Totp(Clock.fixed(Instant.ofEpochSecond(epochSecond), ZoneOffset.UTC));
	}

	@Test
	void rfc6238_테스트값과_같은_코드를_만든다() {
		assertThat(RFC_SECRET).isEqualTo("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
		// RFC 값은 8자리 → 앞 2자리를 뺀 6자리와 비교
		assertThat(Totp.codeAt(RFC_SECRET, 59 / 30)).isEqualTo("287082");
		assertThat(Totp.codeAt(RFC_SECRET, 1111111109L / 30)).isEqualTo("081804");
		assertThat(Totp.codeAt(RFC_SECRET, 1234567890L / 30)).isEqualTo("005924");
		assertThat(Totp.codeAt(RFC_SECRET, 2000000000L / 30)).isEqualTo("279037");
	}

	@Test
	void 앞뒤_30초까지_허용하고_사용한_step은_다시_쓸_수_없다() {
		long now = 1234567890L;
		long step = now / 30;
		Totp totp = totpAt(now);

		assertThat(totp.verify(RFC_SECRET, Totp.codeAt(RFC_SECRET, step - 1), -1)).hasValue(step - 1);
		assertThat(totp.verify(RFC_SECRET, Totp.codeAt(RFC_SECRET, step + 1), -1)).hasValue(step + 1);
		assertThat(totp.verify(RFC_SECRET, Totp.codeAt(RFC_SECRET, step + 2), -1)).isEmpty();
		// 이미 step을 사용했으면 같은 코드는 거부
		assertThat(totp.verify(RFC_SECRET, Totp.codeAt(RFC_SECRET, step), step)).isEmpty();
	}

	@Test
	void 시계가_어긋난_코드는_차이를_알려준다() {
		long now = 1234567890L;
		long step = now / 30;
		Totp totp = totpAt(now);

		assertThat(totp.findClockDriftSeconds(RFC_SECRET, Totp.codeAt(RFC_SECRET, step + 4))).hasValue(120);
		assertThat(totp.findClockDriftSeconds(RFC_SECRET, Totp.codeAt(RFC_SECRET, step - 3))).hasValue(-90);
		assertThat(totp.findClockDriftSeconds(RFC_SECRET, "000000")).isEmpty();
	}

	@Test
	void 새_비밀키는_Base32_32자이고_otpauth_URL을_만든다() {
		Totp totp = totpAt(0);
		String secret = totp.generateSecret();

		assertThat(secret).hasSize(32).matches("[A-Z2-7]+");
		assertThat(Totp.base32Encode(Totp.base32Decode(secret))).isEqualTo(secret);
		assertThat(totp.otpauthUrl("EC-PRO", "admin", secret))
				.isEqualTo("otpauth://totp/EC-PRO%3Aadmin?secret=" + secret
						+ "&issuer=EC-PRO&algorithm=SHA1&digits=6&period=30");
	}
}
