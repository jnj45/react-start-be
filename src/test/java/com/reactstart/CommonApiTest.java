package com.reactstart;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** 공통코드·즐겨찾기·그리드 개인화·품목검색 API 테스트 */
class CommonApiTest extends ApiTestSupport {

	@Test
	void 공통코드_전체와_사용중만_조회() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/codes/PR_STATUS").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(6)))
				.andExpect(jsonPath("$[0].code").value("DRAFT"))
				.andExpect(jsonPath("$[0].name").value("작성중"));
		mockMvc.perform(get("/codes/PR_STATUS").param("useYn", "Y").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(5)));
		mockMvc.perform(get("/codes/NOPE").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("없는 코드그룹입니다: NOPE"));
	}

	@Test
	void 즐겨찾기_등록_해제() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(put("/favorites/purchase.request.register").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/favorites").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasItem("purchase.request.register")));
		// 일반사용자는 시스템관리 화면을 즐겨찾기할 수 없다
		mockMvc.perform(put("/favorites/system.basic.user").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/favorites/purchase.request.register").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/favorites").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", not(hasItem("purchase.request.register"))));
	}

	@Test
	void 그리드_설정_저장_조회_초기화() throws Exception {
		String token = bearer("user1");
		String url = "/grid-settings/test.grid";
		mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(content().string("null"));

		String layout = "{\"layout\":[{\"column\":\"prNo\",\"width\":120,\"visible\":true},"
				+ "{\"group\":\"g1\",\"items\":[{\"column\":\"qty\",\"width\":80,\"visible\":false}]}]}";
		mockMvc.perform(put(url).header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(layout))
				.andExpect(status().isNoContent());
		mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(content().json(layout));

		mockMvc.perform(put(url).header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"layout\":{}}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("그리드 설정 형식이 올바르지 않습니다."));

		mockMvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNoContent());
		mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(content().string("null"));
	}

	@Test
	void 품목검색_부분일치와_대소문자_무시() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/items").param("itemName", "모니터").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].itemName", hasItem("27인치 모니터")))
				.andExpect(jsonPath("$[0].model").doesNotExist());
		// % 는 와일드카드가 아니라 글자로 검색된다
		mockMvc.perform(get("/items").param("itemName", "%").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(0)));
	}
}
