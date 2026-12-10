package com.reactstart.auth;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.reactstart.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/** 로그인·OTP·메뉴 권한 API 테스트 (통합 테스트 설정은 ApiTestSupport 참고) */
class AuthApiTest extends ApiTestSupport {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void 비밀번호가_틀리면_401_메시지() throws Exception {
		mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":\"user1\",\"password\":\"wrong\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("아이디 또는 비밀번호가 올바르지 않습니다."));
	}

	@Test
	void 토큰_없이_호출하면_401_JSON() throws Exception {
		mockMvc.perform(get("/menus"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("인증이 만료되었습니다."));
	}

	@Test
	void 일반사용자는_시스템관리_메뉴가_없다() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userName").value("홍길동"))
				.andExpect(jsonPath("$.role").value("USER"));
		mockMvc.perform(get("/menus").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].menuId", not(hasItem("system"))))
				.andExpect(jsonPath("$[1].children[0].children[0].path").value("/purchase/request/register"))
				.andExpect(jsonPath("$[1].children[0].children[0].children").doesNotExist());
	}

	@Test
	void 관리자는_QR_등록_후_OTP로_로그인하고_시스템관리_메뉴를_본다() throws Exception {
		// 이 테스트 안에서만 OTP 미등록 상태로 만든다 (끝나면 롤백)
		jdbcTemplate.update("DELETE FROM user_otp WHERE user_id = 'admin'");
		jdbcTemplate.update("DELETE FROM trusted_device WHERE user_id = 'admin'");

		String login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":\"admin\",\"password\":\"1111\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OTP_SETUP_REQUIRED"))
				.andExpect(jsonPath("$.accessToken").doesNotExist())
				.andReturn().getResponse().getContentAsString();
		String otpToken = JsonPath.read(login, "$.otpToken");
		String secret = JsonPath.read(login, "$.setup.secret");

		// 틀린 코드 → 401, 남은 횟수 안내
		mockMvc.perform(post("/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
						.content(verifyBody(otpToken, "000000", false)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("인증번호가 올바르지 않습니다. (남은 횟수 4회)"));

		// 앱이 만드는 것과 같은 현재 코드 → 로그인 완료 + 신뢰 기기 토큰
		String code = Totp.codeAt(secret, System.currentTimeMillis() / 1000 / 30);
		String verified = mockMvc.perform(post("/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
						.content(verifyBody(otpToken, code, true)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OK"))
				.andExpect(jsonPath("$.user.role").value("ADMIN"))
				.andReturn().getResponse().getContentAsString();
		String accessToken = JsonPath.read(verified, "$.accessToken");
		String trustedDeviceToken = JsonPath.read(verified, "$.trustedDeviceToken");

		mockMvc.perform(get("/menus").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].menuId", hasItem("system")));

		// 같은 otpToken은 더 이상 쓸 수 없다 → 410
		mockMvc.perform(post("/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
						.content(verifyBody(otpToken, code, false)))
				.andExpect(status().isGone());

		// 신뢰 기기 토큰을 보내면 OTP 없이 바로 로그인
		mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":\"admin\",\"password\":\"1111\",\"trustedDeviceToken\":\"" + trustedDeviceToken + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OK"));
	}

	private static String verifyBody(String otpToken, String code, boolean rememberDevice) {
		return "{\"otpToken\":\"" + otpToken + "\",\"code\":\"" + code + "\",\"rememberDevice\":" + rememberDevice + "}";
	}
}
