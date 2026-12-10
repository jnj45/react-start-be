package com.reactstart.menu;

/**
 * menu 테이블 한 행 (트리로 만들기 전)
 *
 * @param path      화면 URL. 화면(말단) 메뉴만 있고 그룹 메뉴는 null
 * @param adminOnly true면 관리자만 볼 수 있다 (하위 메뉴 포함)
 */
public record MenuRow(String menuId, String parentId, String menuName, String path, boolean adminOnly) {

	public boolean isScreen() {
		return path != null;
	}
}
