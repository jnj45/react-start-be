package com.reactstart.menu;

import java.util.List;
import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 메뉴·즐겨찾기 API (프론트 app/menu/api.ts). 컨트롤러 작성법은 auth/AuthController.java 상단 참고.
 *   GET    /menus              로그인 사용자의 권한별 메뉴 트리
 *   GET    /favorites          즐겨찾기 menuId 목록
 *   PUT    /favorites/{menuId} 즐겨찾기 등록 (204)
 *   DELETE /favorites/{menuId} 즐겨찾기 해제 (204)
 */
@RestController
public class MenuController {

	private final MenuService menuService;

	public MenuController(MenuService menuService) {
		this.menuService = menuService;
	}

	@GetMapping("/menus")
	public List<MenuNode> menus(@CurrentUser LoginUser user) {
		return menuService.menusFor(user);
	}

	@GetMapping("/favorites")
	public List<String> favorites(@CurrentUser LoginUser user) {
		return menuService.favorites(user);
	}

	/** @PathVariable: URL 경로의 {menuId} 부분. 예) PUT /favorites/purchase.request.register */
	@PutMapping("/favorites/{menuId}")
	public ResponseEntity<Void> addFavorite(@CurrentUser LoginUser user, @PathVariable String menuId) {
		menuService.addFavorite(user, menuId);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/favorites/{menuId}")
	public ResponseEntity<Void> removeFavorite(@CurrentUser LoginUser user, @PathVariable String menuId) {
		menuService.removeFavorite(user, menuId);
		return ResponseEntity.noContent().build();
	}
}
