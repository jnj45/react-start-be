package com.reactstart;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.reactstart.common.security.JwtTokenProvider;
import com.reactstart.common.security.LoginUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * API 통합 테스트 공통 부모 클래스. 로컬 DB(application-local.yml)와 샘플데이터(db/sample)를 사용한다.
 *
 * - @SpringBootTest: 실제 애플리케이션 전체(Bean, DB 연결, 보안)를 띄운다. 여러 테스트 클래스가 같은 설정이면 한 번만 띄워 재사용
 * - @AutoConfigureMockMvc: 서버를 실제 포트로 띄우지 않고 MockMvc로 HTTP 요청을 흉내 낸다
 * - @Transactional: 테스트 메서드가 끝나면 DB 변경을 모두 롤백 → 테스트가 로컬 데이터를 바꾸지 않는다
 * - MockMvc 요청 경로에는 context-path(/api)를 붙이지 않는다
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTestSupport {

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	/**
	 * 관리자(admin) "Bearer 토큰" 헤더 값. admin은 구글 OTP를 써서 로그인 API로는 토큰을 받을 수 없으므로
	 * 서버의 토큰 발급기(JwtTokenProvider)로 직접 발급한다 (샘플 계정 admin과 같은 정보).
	 */
	protected String adminBearer() {
		return "Bearer " + jwtTokenProvider.issue(new LoginUser("admin", "관리자", "정보시스템팀", "ADMIN"));
	}

	/** OTP를 쓰지 않는 계정으로 로그인해 "Bearer 토큰" 헤더 값을 돌려준다 */
	protected String bearer(String userId) throws Exception {
		String body = mockMvc.perform(post("/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":\"" + userId + "\",\"password\":\"1111\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OK"))
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.read(body, "$.accessToken");
	}
}
