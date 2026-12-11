package com.reactstart.grid;

import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * 그리드 개인화 설정 API (프론트 shared/grid/api.ts). API 문서 어노테이션은 auth/AuthController.java 상단 참고.
 *   GET    /grid-settings/{gridId}   저장된 설정 (없으면 null)
 *   PUT    /grid-settings/{gridId}   저장 (본문: { layout }) → 204
 *   DELETE /grid-settings/{gridId}   초기화 → 204
 * 사용자는 토큰으로 판단하므로 요청에 사용자 ID를 넣지 않는다.
 */
@Tag(name = "그리드 개인화", description = "사용자별 그리드 컬럼 순서·너비·표시 여부")
@RestController
@RequestMapping("/grid-settings")
public class GridSettingController {

	private final GridSettingService gridSettingService;

	public GridSettingController(GridSettingService gridSettingService) {
		this.gridSettingService = gridSettingService;
	}

	@Operation(summary = "그리드 설정 조회", description = "저장된 설정 `{ \"layout\": [...] }`. 저장한 적이 없으면 `null`")
	@GetMapping("/{gridId}")
	public JsonNode findGridSetting(@CurrentUser LoginUser user,
			@Parameter(description = "그리드 ID (화면 안에서 고유)", example = "purchase.request.register.list") @PathVariable String gridId) {
		return gridSettingService.findGridSetting(user, gridId);
	}

	@Operation(summary = "그리드 설정 저장", description = "본문 `{ \"layout\": [...] }` (그리드 레이아웃 배열). 기존 설정을 덮어쓴다.")
	@ApiResponse(responseCode = "204", description = "성공 (본문 없음)")
	@ApiResponse(responseCode = "400", description = "layout이 배열이 아니거나 gridId가 너무 김")
	@PutMapping("/{gridId}")
	public ResponseEntity<Void> save(@CurrentUser LoginUser user,
			@Parameter(description = "그리드 ID (화면 안에서 고유)", example = "purchase.request.register.list") @PathVariable String gridId,
			@RequestBody JsonNode body) {
		gridSettingService.save(user, gridId, body);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "그리드 설정 초기화", description = "저장된 설정을 지운다. 이후 조회하면 `null`")
	@ApiResponse(responseCode = "204", description = "성공 (본문 없음)")
	@DeleteMapping("/{gridId}")
	public ResponseEntity<Void> reset(@CurrentUser LoginUser user,
			@Parameter(description = "그리드 ID (화면 안에서 고유)", example = "purchase.request.register.list") @PathVariable String gridId) {
		gridSettingService.reset(user, gridId);
		return ResponseEntity.noContent().build();
	}
}
