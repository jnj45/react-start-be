package com.reactstart.purchase.request;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import com.reactstart.ApiTestSupport;
import com.reactstart.common.config.WebConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** 구매요청 API 테스트 (샘플데이터 15건 기준) */
class PurchaseRequestApiTest extends ApiTestSupport {

	private static final LocalDate TODAY = LocalDate.now(WebConfig.BUSINESS_ZONE);
	/** 샘플데이터 PR2026120004의 첨부파일 ID (파일 2개) */
	private static final String SAMPLE_ATTACH_ID = "00000000-0000-4000-8000-000000000004";

	@Test
	void 검색조건_날짜_검증() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("구매요청일자를 입력하세요."));
		mockMvc.perform(get("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.param("reqDateFrom", "2026-01-01").param("reqDateTo", "2027-01-01"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("구매요청일자는 1년 이내로 조회할 수 있습니다."));
	}

	@Test
	void 상세의_첨부파일_포함과_빈_날짜의_빈문자열_변환() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/purchase-requests/PR2026120004").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.prNo").value("PR2026120004"))
				.andExpect(jsonPath("$.detail").doesNotExist())
				.andExpect(jsonPath("$.contractStart").value(""))
				.andExpect(jsonPath("$.attachId").value(SAMPLE_ATTACH_ID))
				.andExpect(jsonPath("$.attachments", hasSize(2)))
				.andExpect(jsonPath("$.attachments[0].attachSeq").value(1))
				.andExpect(jsonPath("$.attachments[0].orgFileName").value("전기설비_설계도면.dwg"));
		// 첨부파일이 없는 건은 attachId '' + 빈 목록
		mockMvc.perform(get("/purchase-requests/PR2026120001").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.attachId").value(""))
				.andExpect(jsonPath("$.attachments", hasSize(0)));
		mockMvc.perform(get("/purchase-requests/NOPE").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("구매요청을 찾을 수 없습니다."));
	}

	@Test
	void 등록_시_로그인_사용자_저장과_목록_조회() throws Exception {
		String token = bearer("user1");
		String created = mockMvc.perform(post("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "테스트 구매요청", "2")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.prNo", startsWith("PR" + TODAY.format(DateTimeFormatter.ofPattern("yyyyMM")))))
				.andReturn().getResponse().getContentAsString();
		String prNo = JsonPath.read(created, "$.prNo");

		mockMvc.perform(get("/purchase-requests/" + prNo).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.prStatus").value("DRAFT"))
				.andExpect(jsonPath("$.requester").value("홍길동"))
				.andExpect(jsonPath("$.reqDept").value("구매팀"))
				.andExpect(jsonPath("$.reqDate").value(TODAY.toString()))
				.andExpect(jsonPath("$.approvalStatus").value("NONE"));

		mockMvc.perform(get("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.param("reqDateFrom", TODAY.toString()).param("reqDateTo", TODAY.toString())
						.param("prName", "테스트").param("company", ""))
				.andExpect(jsonPath("$[0].prNo").value(prNo));

		// 작성중 건 수정 → 구매요청, 품목은 통째로 교체
		mockMvc.perform(put("/purchase-requests/" + prNo).header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("REQUEST", "테스트 구매요청(수정)", "5")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.prNo").value(prNo));
		mockMvc.perform(get("/purchase-requests/" + prNo + "/items").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].seq").value(1))
				.andExpect(jsonPath("$[0].qty").value(5))
				.andExpect(jsonPath("$[0].progressStatus").value("구매요청"));

		// 구매요청 상태가 되면 더 이상 수정할 수 없다
		mockMvc.perform(put("/purchase-requests/" + prNo).header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "다시 수정", "1")))
				.andExpect(status().isConflict());
	}

	@Test
	void 다른_사람_작성중_건의_수정_차단과_필수값_서버_검증() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(put("/purchase-requests/PR2026120001").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "남의 건", "1")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("본인이 작성한 구매요청만 수정할 수 있습니다."));
		mockMvc.perform(post("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", " ", "1")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("구매요청명은(는) 필수입니다."));
		mockMvc.perform(post("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "수량 0", "0")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("구매요청품목 1행의 요청수량·납품장소를 확인하세요."));
	}

	@Test
	void 첨부파일_ID_저장과_수정_시_빈값이면_유지() throws Exception {
		String token = bearer("user1");
		String created = mockMvc.perform(post("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "첨부 테스트", "1", SAMPLE_ATTACH_ID)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String prNo = JsonPath.read(created, "$.prNo");
		mockMvc.perform(put("/purchase-requests/" + prNo).header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "첨부 테스트(수정)", "1", "")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/purchase-requests/" + prNo).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.attachId").value(SAMPLE_ATTACH_ID))
				.andExpect(jsonPath("$.attachments", hasSize(2)));

		// 업로드된 적 없는 ID·형식이 틀린 ID는 저장하지 않는다
		mockMvc.perform(post("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(saveBody("DRAFT", "첨부 테스트", "1", "11111111-1111-4111-8111-111111111111")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("첨부파일 정보를 찾을 수 없습니다. 파일을 다시 올려 주세요."));
		mockMvc.perform(post("/purchase-requests").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content(saveBody("DRAFT", "첨부 테스트", "1", "../etc")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("첨부파일 ID 형식이 올바르지 않습니다."));
	}

	private static String saveBody(String action, String prName, String qty) {
		return saveBody(action, prName, qty, "");
	}

	private static String saveBody(String action, String prName, String qty, String attachId) {
		String due = TODAY.plusDays(14).toString();
		return """
				{"action":"%s","company":"ECBANK","prName":"%s","itemType":"GOODS","contractType":"GENERAL",
				 "reqType":"REGULAR","inOut":"DOMESTIC","currency":"KRW","budget":1000000,"dueDate":"%s",
				 "contractStart":"","contractEnd":"","reqDate":"","remark":"","attachId":"%s",
				 "items":[{"itemCode":"002031","itemName":"A4 복사용지","spec":"80g 2,500매/박스","reqUnit":"BOX",
				           "orderUnit":"BOX","minOrderQty":5,"orderConvQty":1,"qty":%s,"deliveryPlace":"본사 구매팀",
				           "model":"","remark":""}]}
				""".formatted(action, prName, due, attachId, qty);
	}
}
