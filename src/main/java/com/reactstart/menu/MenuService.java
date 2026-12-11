package com.reactstart.menu;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.reactstart.common.error.ApiException;
import com.reactstart.common.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 권한별 메뉴 트리, 즐겨찾기 (프론트 mocks/handlers/menu.ts와 같은 규칙)
 * - 관리자(ADMIN)는 전체, 그 외는 admin_only 메뉴(시스템관리)와 그 하위를 제외
 * - 즐겨찾기는 자기가 볼 수 있는 화면(말단) 메뉴만 등록 가능
 * 서비스 작성법(@Service, 생성자 주입, @Transactional)은 auth/AuthService.java 상단 참고.
 */
@Service
public class MenuService {

	private final MenuMapper menuMapper;

	public MenuService(MenuMapper menuMapper) {
		this.menuMapper = menuMapper;
	}

	public List<MenuNode> findMenus(LoginUser user) {
		List<MenuRecord> rows = menuMapper.findMenus();
		// 부모ID → 자식 목록. LinkedHashMap/ArrayList는 넣은 순서(=정렬순서)를 유지한다
		Map<String, List<MenuRecord>> childrenOf = new LinkedHashMap<>();
		for (MenuRecord row : rows) {
			// computeIfAbsent: 키가 없으면 새 리스트를 만들어 넣고, 그 리스트를 돌려준다
			childrenOf.computeIfAbsent(row.parentId(), key -> new ArrayList<>()).add(row);
		}
		return buildTree(childrenOf, null, user.isAdmin());
	}

	/** 재귀: parentId의 자식들을 노드로 만들고, 각 자식의 자식도 같은 방식으로 만든다 */
	private List<MenuNode> buildTree(Map<String, List<MenuRecord>> childrenOf, String parentId, boolean admin) {
		List<MenuNode> nodes = new ArrayList<>();
		for (MenuRecord row : childrenOf.getOrDefault(parentId, List.of())) {
			if (row.adminOnly() && !admin) {
				continue;
			}
			if (row.isScreen()) {
				nodes.add(new MenuNode(row.menuId(), row.menuName(), row.path(), null));
				continue;
			}
			List<MenuNode> children = buildTree(childrenOf, row.menuId(), admin);
			if (!children.isEmpty()) { // 볼 수 있는 하위 화면이 없는 그룹은 숨긴다
				nodes.add(new MenuNode(row.menuId(), row.menuName(), null, children));
			}
		}
		return nodes;
	}

	public List<String> findFavorites(LoginUser user) {
		return menuMapper.findFavorites(user.userId());
	}

	@Transactional
	public void addFavorite(LoginUser user, String menuId) {
		if (!screenIds(findMenus(user)).contains(menuId)) {
			throw ApiException.notFound("즐겨찾기할 수 없는 메뉴입니다.");
		}
		menuMapper.insertFavorite(user.userId(), menuId);
	}

	@Transactional
	public void removeFavorite(LoginUser user, String menuId) {
		menuMapper.deleteFavorite(user.userId(), menuId);
	}

	/** 트리에서 화면(말단) 메뉴의 menuId를 모두 모은다 */
	private static Set<String> screenIds(List<MenuNode> nodes) {
		Set<String> ids = new HashSet<>();
		for (MenuNode node : nodes) {
			if (node.children() == null) {
				ids.add(node.menuId());
			} else {
				ids.addAll(screenIds(node.children()));
			}
		}
		return ids;
	}
}
