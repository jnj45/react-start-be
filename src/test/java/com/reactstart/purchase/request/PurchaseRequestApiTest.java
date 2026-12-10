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
	void 상세에는_첨부파일이_포함되고_빈_날짜는_빈문자열() throws Exception {
		String token = bearer("user1");
		mockMvc.perform(get("/purchase-requests/PR2026120004").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.prNo").value("PR2026120004"))
				.andExpect(jsonPath("$.detail").doesNotExist())
				.andExpect(jsonPath("$.contractStart").value(""))
				.andExpect(jsonPath("$.attachments", hasSize(2)))
				.andExpect(jsonPath("$.attachments[0].fileName").value("전기설비_설계도면.dwg"));
		mockMvc.perform(get("/purchase-requests/NOPE").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("구매요청을 찾을 수 없습니다."));
	}

	@Test
	void 등록하면_로그인_사용자로_저장되고_목록에_조회된다() throws Exception {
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
	void 다른_사람의_작성중_건은_수정할_수_없고_필수값은_서버도_검증한다() throws Exception {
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

	private static String saveBody(String action, String prName, String qty) {
		String due = TODAY.plusDays(14).toString();
		return """
				{"action":"%s","company":"ECBANK","prName":"%s","itemType":"GOODS","contractType":"GENERAL",
				 "reqType":"REGULAR","inOut":"DOMESTIC","currency":"KRW","budget":1000000,"dueDate":"%s",
				 "contractStart":"","contractEnd":"","reqDate":"","remark":"",
				 "items":[{"itemCode":"002031","itemName":"A4 복사용지","spec":"80g 2,500매/박스","reqUnit":"BOX",
				           "orderUnit":"BOX","minOrderQty":5,"orderConvQty":1,"qty":%s,"deliveryPlace":"본사 구매팀",
				           "model":"","remark":""}]}
				""".formatted(action, prName, due, qty);
	}
}
