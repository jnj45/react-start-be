package com.reactstart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

/**
 * API 문서(springdoc, common/config/OpenApiConfig) 테스트.
 * 문서가 API 명세의 기준이므로, 새 API를 추가했을 때 문서 규칙을 어기면 여기서 실패한다.
 */
class OpenApiDocsTest extends ApiTestSupport {

	@Test
	void 토큰_없는_API_문서_열람() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("react-start API"));
		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isOk());
	}

	/**
	 * 모든 API는 성공(2xx) 응답이 문서에 있어야 하고, 4xx 응답 본문은 ErrorResponse { message } 여야 한다.
	 * 성공 응답이 없다고 실패하면: 그 메서드에 @ApiResponse를 쓰면서 200(또는 204)을 빠뜨린 것 (auth/AuthController 상단 참고)
	 */
	@Test
	@SuppressWarnings("unchecked")
	void 모든_API의_성공_응답과_message_형식_오류_응답() throws Exception {
		Map<String, Map<String, Object>> paths = JsonPath.read(apiDocs(), "$.paths");
		List<String> problems = new ArrayList<>();
		paths.forEach((path, operations) -> operations.forEach((method, operation) -> {
			String api = method.toUpperCase() + " " + path;
			Map<String, Object> responses = (Map<String, Object>) ((Map<String, Object>) operation).get("responses");
			if (responses.keySet().stream().noneMatch(code -> code.startsWith("2"))) {
				problems.add(api + ": 성공(2xx) 응답이 없음");
			}
			responses.forEach((code, response) -> {
				if (code.startsWith("4") && !response.toString().contains("#/components/schemas/ErrorResponse")) {
					problems.add(api + ": " + code + " 응답이 ErrorResponse 형식이 아님");
				}
			});
		}));
		assertThat(problems).isEmpty();
	}

	/**
	 * 모든 API는 한국어 그룹(@Tag)과 제목(@Operation summary)이 있어야 한다.
	 * 실패하면: 컨트롤러 클래스에 @Tag(name = "한국어 그룹명"), 메서드에 @Operation(summary = "...")를 붙인다 (auth/AuthController 참고)
	 * (@Tag가 없으면 springdoc이 클래스 이름으로 "xxx-controller" 그룹을 만든다)
	 */
	@Test
	@SuppressWarnings("unchecked")
	void 모든_API의_한국어_그룹과_제목() throws Exception {
		Map<String, Map<String, Object>> paths = JsonPath.read(apiDocs(), "$.paths");
		List<String> problems = new ArrayList<>();
		paths.forEach((path, operations) -> operations.forEach((method, value) -> {
			String api = method.toUpperCase() + " " + path;
			Map<String, Object> operation = (Map<String, Object>) value;
			List<String> tags = (List<String>) operation.getOrDefault("tags", List.of());
			if (tags.isEmpty() || tags.stream().noneMatch(tag -> tag.matches(".*[가-힣].*"))) {
				problems.add(api + ": 한국어 @Tag가 없음 (현재 그룹: " + tags + ")");
			}
			Object summary = operation.get("summary");
			if (summary == null || summary.toString().isBlank()) {
				problems.add(api + ": @Operation(summary)가 없음");
			}
		}));
		assertThat(problems).isEmpty();
	}

	@Test
	void 로그인_사용자_파라미터의_문서_제외() throws Exception {
		String docs = apiDocs();
		// @CurrentUser LoginUser 는 토큰에서 채우므로 요청 파라미터가 아니다
		List<String> favoriteParams = JsonPath.read(docs, "$.paths['/favorites/{menuId}'].put.parameters[*].name");
		assertThat(favoriteParams).containsExactly("menuId");
		assertThat(JsonPath.<Map<String, Object>>read(docs, "$.paths['/menus'].get")).doesNotContainKey("parameters");
		// 쿼리스트링 record는 필드별 파라미터로 펼쳐지고, 서비스에서 검증하는 필수값도 표시된다
		List<Boolean> required = JsonPath.read(docs, "$.paths['/purchase-requests'].get.parameters[?(@.name == 'reqDateFrom')].required");
		assertThat(required).containsExactly(true);
	}

	@Test
	void 공개_API의_토큰_불필요_표시와_나머지_API의_401_응답() throws Exception {
		String docs = apiDocs();
		List<Object> loginSecurity = JsonPath.read(docs, "$.paths['/auth/login'].post.security");
		assertThat(loginSecurity).isEmpty();
		assertThat(JsonPath.<Map<String, Object>>read(docs, "$.paths['/auth/login'].post.responses")).containsKey("200");
		assertThat(JsonPath.<Map<String, Object>>read(docs, "$.paths['/auth/me'].get.responses")).containsKey("401");
	}

	/**
	 * operationId는 프론트 코드 생성 도구(orval)가 만드는 함수·훅 이름이 되므로 앱 전체에서 고유해야 한다.
	 * 실패하면: @Operation(operationId = "...")로 직접 적은 값이 다른 API와 겹친 것 (자동 규칙은 OpenApiConfig.operationIdCustomizer)
	 */
	@Test
	void 모든_API의_고유한_operationId() throws Exception {
		String docs = apiDocs();
		List<String> operationIds = JsonPath.read(docs, "$.paths.*.*.operationId");
		assertThat(operationIds).doesNotHaveDuplicates()
				.noneMatch(id -> id.matches(".*_\\d+$")); // springdoc이 중복을 피하려고 붙이는 search_1 같은 이름
		// <도메인><메서드명>, 메서드명에 도메인이 이미 있으면 그대로
		assertThat(JsonPath.<String>read(docs, "$.paths['/purchase-requests'].get.operationId")).isEqualTo("purchaseRequestSearch");
		assertThat(JsonPath.<String>read(docs, "$.paths['/items'].get.operationId")).isEqualTo("itemSearch");
		assertThat(JsonPath.<String>read(docs, "$.paths['/grid-settings/{gridId}'].put.operationId")).isEqualTo("gridSettingSave");
		assertThat(JsonPath.<String>read(docs, "$.paths['/codes/{groupCode}'].get.operationId")).isEqualTo("findCodes");
	}

	/**
	 * 응답 record 필드는 모두 필수로 표시되어야 프론트 생성 타입이 prNo?: string 이 아니라 prNo: string 이 된다.
	 * JSON에서 빠질 수 있는 필드만 @Schema(requiredMode = NOT_REQUIRED) (OpenApiConfig.optionalFieldCollector, responseRequiredCustomizer)
	 */
	@Test
	void 응답_스키마의_필드_필수_표시() throws Exception {
		String docs = apiDocs();
		Map<String, Object> prFields = JsonPath.read(docs, "$.components.schemas.PurchaseRequest.properties");
		List<String> prRequired = JsonPath.read(docs, "$.components.schemas.PurchaseRequest.required");
		assertThat(prRequired).containsExactlyInAnyOrderElementsOf(prFields.keySet()).contains("prNo", "reqDate");
		assertThat(JsonPath.<List<String>>read(docs, "$.components.schemas.Attachment.required"))
				.containsExactlyInAnyOrder("attachId", "attachSeq", "orgFileName", "fileSize");
		assertThat(JsonPath.<List<String>>read(docs, "$.components.schemas.ErrorResponse.required")).containsExactly("message");
		// NOT_REQUIRED 필드(@JsonInclude(NON_NULL)로 null이면 빠짐)는 필수에서 제외
		assertThat(JsonPath.<List<String>>read(docs, "$.components.schemas.LoginResponse.required")).containsExactly("status");
		assertThat(JsonPath.<List<String>>read(docs, "$.components.schemas.MenuNode.required"))
				.containsExactlyInAnyOrder("menuId", "menuName");
		// 요청 스키마는 검증 어노테이션대로 (선택 필드 remark는 필수가 아님)
		assertThat(JsonPath.<List<String>>read(docs, "$.components.schemas.LoginRequest.required"))
				.containsExactlyInAnyOrder("userId", "password");
		assertThat(JsonPath.<List<String>>read(docs, "$.components.schemas.PurchaseRequestSaveRequest.required"))
				.contains("prName").doesNotContain("remark");
	}

	private String apiDocs() throws Exception {
		return mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
	}
}
