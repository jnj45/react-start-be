package com.reactstart.menu;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * GET /menus 응답의 트리 노드 (프론트 app/menu/types.ts 의 MenuNode)
 * 화면(말단) 메뉴는 path만, 그룹 메뉴는 children만 가진다 → null인 쪽은 JSON에서 뺀다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MenuNode(String menuId, String menuName, String path, List<MenuNode> children) {
}
