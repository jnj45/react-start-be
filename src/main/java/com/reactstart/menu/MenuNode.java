package com.reactstart.menu;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /menus 응답의 트리 노드 (프론트 app/menu/types.ts 의 MenuNode). @Schema 설명은 auth/LoginRequest 참고.
 * 화면(말단) 메뉴는 path만, 그룹 메뉴는 children만 가진다 → null인 쪽은 JSON에서 뺀다 (그래서 문서에도 NOT_REQUIRED, auth/LoginResponse 참고).
 */
@Schema(description = "메뉴 트리 노드. 그룹 메뉴는 children만, 화면 메뉴는 path만 가진다")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MenuNode(
		@Schema(description = "메뉴 ID", example = "purchase.request.register") String menuId,
		@Schema(description = "메뉴명") String menuName,
		@Schema(description = "화면 경로 (화면 메뉴만)", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String path,
		@Schema(description = "하위 메뉴 (그룹 메뉴만)", requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<MenuNode> children) {
}
