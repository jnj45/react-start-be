package com.reactstart.grid;

import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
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
 * 그리드 개인화 설정 API (프론트 shared/grid/api.ts)
 *   GET    /grid-settings/{gridId}   저장된 설정 (없으면 null)
 *   PUT    /grid-settings/{gridId}   저장 (본문: { layout }) → 204
 *   DELETE /grid-settings/{gridId}   초기화 → 204
 * 사용자는 토큰으로 판단하므로 요청에 사용자 ID를 넣지 않는다.
 */
@RestController
@RequestMapping("/grid-settings")
public class GridSettingController {

	private final GridSettingService gridSettingService;

	public GridSettingController(GridSettingService gridSettingService) {
		this.gridSettingService = gridSettingService;
	}

	@GetMapping("/{gridId}")
	public JsonNode find(@CurrentUser LoginUser user, @PathVariable String gridId) {
		return gridSettingService.find(user, gridId);
	}

	@PutMapping("/{gridId}")
	public ResponseEntity<Void> save(@CurrentUser LoginUser user, @PathVariable String gridId,
			@RequestBody JsonNode body) {
		gridSettingService.save(user, gridId, body);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{gridId}")
	public ResponseEntity<Void> reset(@CurrentUser LoginUser user, @PathVariable String gridId) {
		gridSettingService.reset(user, gridId);
		return ResponseEntity.noContent().build();
	}
}
