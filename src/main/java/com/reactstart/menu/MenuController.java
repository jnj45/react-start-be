package com.reactstart.menu;

import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 메뉴·즐겨찾기 API (프론트 app/menu/api.ts). 컨트롤러·API 문서 어노테이션 작성법은 auth/AuthController.java 상단 참고.
 *   GET    /menus              로그인 사용자의 권한별 메뉴 트리
 *   GET    /favorites          즐겨찾기 menuId 목록
 *   PUT    /favorites/{menuId} 즐겨찾기 등록 (204)
 *   DELETE /favorites/{menuId} 즐겨찾기 해제 (204)
 */
@Tag(name = "메뉴·즐겨찾기", description = "로그인 사용자의 권한별 메뉴 트리와 즐겨찾기")
@RestController
public class MenuController {

	private final MenuService menuService;

	public MenuController(MenuService menuService) {
		this.menuService = menuService;
	}

	@Operation(summary = "메뉴 트리", description = "로그인 사용자의 권한(ADMIN/USER)으로 볼 수 있는 메뉴만. 그룹 메뉴는 `children`, 화면 메뉴는 `path`만 가진다.")
	@GetMapping("/menus")
	public List<MenuNode> findMenus(@CurrentUser LoginUser user) {
		return menuService.findMenus(user);
	}

	@Operation(summary = "즐겨찾기 목록", description = "즐겨찾기한 화면 메뉴의 menuId 목록")
	@GetMapping("/favorites")
	public List<String> findFavorites(@CurrentUser LoginUser user) {
		return menuService.findFavorites(user);
	}

	/** @PathVariable: URL 경로의 {menuId} 부분. 예) PUT /favorites/purchase.request.register */
	@Operation(summary = "즐겨찾기 등록")
	@ApiResponse(responseCode = "204", description = "성공 (본문 없음)")
	@ApiResponse(responseCode = "404", description = "없는 메뉴이거나 권한이 없는 메뉴")
	@PutMapping("/favorites/{menuId}")
	public ResponseEntity<Void> addFavorite(@CurrentUser LoginUser user,
			@Parameter(description = "화면 메뉴 ID", example = "purchase.request.register") @PathVariable String menuId) {
		menuService.addFavorite(user, menuId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "즐겨찾기 해제")
	@ApiResponse(responseCode = "204", description = "성공 (본문 없음)")
	@DeleteMapping("/favorites/{menuId}")
	public ResponseEntity<Void> removeFavorite(@CurrentUser LoginUser user,
			@Parameter(description = "화면 메뉴 ID", example = "purchase.request.register") @PathVariable String menuId) {
		menuService.removeFavorite(user, menuId);
		return ResponseEntity.noContent().build();
	}
}
