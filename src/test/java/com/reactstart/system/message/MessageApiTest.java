package com.reactstart.system.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import com.jayway.jsonpath.JsonPath;
import com.reactstart.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.transaction.AfterTransaction;

/** 메시지관리 API 테스트 (샘플 메시지 COM0001~COM0015, ko·en 기준) */
class MessageApiTest extends ApiTestSupport {

	@Autowired
	private MessageCache messageCache;

	/**
	 * 캐시는 앱 전체에서 하나라 테스트가 끝나도 남는다. 테스트 중 캐시에 올라간 데이터(롤백되어 DB에는 없음)가
	 * 다른 테스트에 보이지 않도록, 롤백이 끝난 뒤 DB 기준으로 다시 불러온다.
	 * [@AfterTransaction] 테스트 트랜잭션이 롤백된 "뒤"에 실행 (@AfterEach는 트랜잭션 안에서 실행된다)
	 */
	@AfterTransaction
	void 캐시_원상복구() {
		messageCache.refresh();
	}

	@Test
	void 일반사용자의_메시지관리_API_차단과_번들_조회_허용() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/messages").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("시스템 관리자만 사용할 수 있습니다."));
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("COM9001", "ko", "테스트", "Y")))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/messages/cache/refresh").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/messages/bundle").param("lang", "ko").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.COM0001").value("저장되었습니다."))
				.andExpect(jsonPath("$.COM0006").value("{0}은(는) 필수값입니다."));
		mockMvc.perform(get("/messages/bundle").param("lang", "xx").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.COM0001").doesNotExist());
		mockMvc.perform(get("/messages/bundle").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("언어를 입력하세요."));
	}

	@Test
	void 메시지_코드와_내용의_부분일치_검색() throws Exception {
		String token = adminBearer();
		mockMvc.perform(get("/messages").param("messageCode", "com0001").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].messageLang").value("en"))
				.andExpect(jsonPath("$[1].messageLang").value("ko"))
				.andExpect(jsonPath("$[1].useYn").value("Y"))
				.andExpect(jsonPath("$[1].createdBy").value("admin"))
				.andExpect(jsonPath("$[1].createdAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")));
		mockMvc.perform(get("/messages").param("messageContent", "필수값").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[*].messageCode", hasItem("COM0006")));
		// {, % 같은 글자도 그대로 검색된다
		mockMvc.perform(get("/messages").param("messageContent", "{0}").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[*].messageCode", hasItem("COM0006")));
		mockMvc.perform(get("/messages").param("messageContent", "%").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void 저장_후_캐시_갱신과_사용안함_메시지_제외() throws Exception {
		String token = adminBearer();
		String body = """
				{"messages":[
				  {"messageCode":"TST0001","messageLang":"ko","messageContent":" {0}건을 처리했습니다. ","useYn":"Y"},
				  {"messageCode":"TST0001","messageLang":"en","messageContent":"{0} processed.","useYn":"Y"}]}
				""";
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.createdCount").value(2))
				.andExpect(jsonPath("$.updatedCount").value(0));

		String list = mockMvc.perform(get("/messages").param("messageCode", "TST0001").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[1].messageContent").value("{0}건을 처리했습니다.")) // 앞뒤 공백 제거
				.andReturn().getResponse().getContentAsString();
		Number koId = JsonPath.read(list, "$[1].messageId");

		// 캐시 갱신 후 번들과 서버 치환에 나온다
		mockMvc.perform(post("/messages/cache/refresh").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/messages/bundle").param("lang", "ko").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.TST0001").value("{0}건을 처리했습니다."));
		assertThat(messageCache.resolve("TST0001", "ko", 3)).isEqualTo("3건을 처리했습니다.");

		// 그리드처럼 수정 행과 신규 행을 한 번에: 수정 행은 사용안함(N)으로 → 캐시에서 빠진다
		String mixed = """
				{"messages":[
				  {"messageId":%d,"messageCode":"TST0001","messageLang":"ko","messageContent":"{0}건 처리 완료","useYn":"N"},
				  {"messageId":null,"messageCode":"TST0002","messageLang":"ko","messageContent":"신규 행","useYn":"Y"}]}
				""".formatted(koId.longValue());
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(mixed))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.createdCount").value(1))
				.andExpect(jsonPath("$.updatedCount").value(1));
		mockMvc.perform(get("/messages").param("messageCode", "TST000").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(3)));
		mockMvc.perform(get("/messages").param("messageCode", "TST0001").param("messageContent", "완료")
						.header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[0].useYn").value("N"))
				.andExpect(jsonPath("$[0].updatedBy").value("admin"));
		mockMvc.perform(post("/messages/cache/refresh").header(HttpHeaders.AUTHORIZATION, token));
		mockMvc.perform(get("/messages/bundle").param("lang", "ko").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.TST0001").doesNotExist());
		// ko에 없으면 코드를 그대로 돌려준다 (en에는 있지만 ko 요청이므로 기본 언어 ko → 없음)
		assertThat(messageCache.resolve("TST0001", "ko", 3)).isEqualTo("TST0001");
		assertThat(messageCache.resolve("TST0001", "en", 3)).isEqualTo("3 processed.");
	}

	@Test
	void 저장_시_필수값_형식_언어_서버_검증() throws Exception {
		String token = adminBearer();
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"messages\":[]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("저장할 메시지를 1건 이상 입력하세요."));
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("TST0001", "ko", " ", "Y")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("1행의 메시지 내용은(는) 필수입니다."));
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("com0001", "ko", "소문자", "Y")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("1행의 메시지 코드는 영문 대문자 3자리와 숫자 4자리로 입력하세요. (예: COM0001)"));
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("TST0001", "jp", "없는 언어", "Y")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("1행의 메시지 언어가 올바르지 않습니다."));
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("TST0001", "ko", "가".repeat(256), "Y")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("1행의 메시지 내용은 255자 이내로 입력하세요."));
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("TST0001", "ko", "사용여부", "X")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("1행의 사용여부는 Y 또는 N으로 입력하세요."));
	}

	@Test
	void 메시지_코드와_언어_중복_차단() throws Exception {
		String token = adminBearer();
		// 기존 메시지와 중복
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody("COM0001", "ko", "중복", "Y")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("메시지 코드와 언어가 중복되었습니다. (COM0001 / ko)"));
		// 요청 안에서 중복 → 아무것도 저장하지 않는다
		String body = """
				{"messages":[
				  {"messageCode":"TST0002","messageLang":"ko","messageContent":"첫째","useYn":"Y"},
				  {"messageCode":"TST0002","messageLang":"ko","messageContent":"둘째","useYn":"Y"}]}
				""";
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("메시지 코드와 언어가 중복되었습니다. (TST0002 / ko)"));
		mockMvc.perform(get("/messages").param("messageCode", "TST0002").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(0)));

		// 수정으로 다른 메시지와 같은 코드·언어로 바꾸기
		long id = messageId(token, "COM0002", "ko");
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(updateBody(id, "COM0001", "ko", "중복", "Y")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("메시지 코드와 언어가 중복되었습니다. (COM0001 / ko)"));
		// 자기 자신과는 중복이 아니다 (코드·언어 그대로 내용만 수정)
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(updateBody(id, "COM0002", "ko", "등록 완료되었습니다.", "Y")))
				.andExpect(status().isOk());
	}

	@Test
	void 수정_행의_없는_메시지와_같은_메시지_중복_검증() throws Exception {
		String token = adminBearer();
		// 신규 행 다음의 수정 행 → 행 번호는 그리드 순서(2행)
		String body = """
				{"messages":[
				  {"messageCode":"TST0003","messageLang":"ko","messageContent":"신규","useYn":"Y"},
				  {"messageId":999999999,"messageCode":"TST0004","messageLang":"ko","messageContent":"없음","useYn":"Y"}]}
				""";
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("2행의 메시지를 찾을 수 없습니다."));
		// 실패하면 신규 행도 저장되지 않는다
		mockMvc.perform(get("/messages").param("messageCode", "TST0003").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(0)));

		long id = messageId(token, "COM0002", "ko");
		String twice = """
				{"messages":[
				  {"messageId":%d,"messageCode":"COM0002","messageLang":"ko","messageContent":"첫째","useYn":"Y"},
				  {"messageId":%d,"messageCode":"COM0002","messageLang":"ko","messageContent":"둘째","useYn":"Y"}]}
				""".formatted(id, id);
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(twice))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("2행의 메시지가 이미 앞 행에 있습니다. 같은 메시지는 한 번만 수정할 수 있습니다."));
	}

	@Test
	void 기존_행의_코드를_바꾸고_그_코드로_신규_등록() throws Exception {
		String token = adminBearer();
		long id = messageId(token, "COM0015", "ko");
		// 신규 행이 앞에 있어도 수정을 먼저 저장하므로 유니크 인덱스에 걸리지 않는다
		String body = """
				{"messages":[
				  {"messageCode":"COM0015","messageLang":"ko","messageContent":"새 COM0015","useYn":"Y"},
				  {"messageId":%d,"messageCode":"COM0016","messageLang":"ko","messageContent":"옮긴 메시지","useYn":"Y"}]}
				""".formatted(id);
		mockMvc.perform(post("/messages").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.createdCount").value(1))
				.andExpect(jsonPath("$.updatedCount").value(1));
		mockMvc.perform(get("/messages").param("messageCode", "COM0015").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[?(@.messageLang == 'ko')].messageContent").value(hasItem("새 COM0015")));
		assertThat(messageId(token, "COM0016", "ko")).isEqualTo(id);
	}

	/** 목록 조회로 코드·언어에 해당하는 메시지 ID를 찾는다 */
	private long messageId(String token, String code, String lang) throws Exception {
		String list = mockMvc.perform(get("/messages").param("messageCode", code).header(HttpHeaders.AUTHORIZATION, token))
				.andReturn().getResponse().getContentAsString();
		List<Number> ids = JsonPath.read(list, "$[?(@.messageCode == '" + code + "' && @.messageLang == '" + lang + "')].messageId");
		return ids.getFirst().longValue();
	}

	private static String createBody(String code, String lang, String content, String useYn) {
		return """
				{"messages":[{"messageCode":"%s","messageLang":"%s","messageContent":"%s","useYn":"%s"}]}
				""".formatted(code, lang, content, useYn);
	}

	private static String updateBody(long id, String code, String lang, String content, String useYn) {
		return """
				{"messages":[{"messageId":%d,"messageCode":"%s","messageLang":"%s","messageContent":"%s","useYn":"%s"}]}
				""".formatted(id, code, lang, content, useYn);
	}
}
