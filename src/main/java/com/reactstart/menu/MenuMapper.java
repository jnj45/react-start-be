package com.reactstart.menu;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 메뉴·즐겨찾기 매퍼 (SQL: resources/mapper/menu/MenuMapper.xml, 작성법은 auth/AuthMapper.java 참고) */
@Mapper
public interface MenuMapper {

	/** 사용 중인 전체 메뉴 (같은 부모 안에서 정렬순서대로) */
	List<MenuRow> findAllMenus();

	/** 즐겨찾기 menuId (등록한 순서대로) */
	List<String> findFavorites(String userId);

	/** 이미 있으면 그대로 둔다 */
	void insertFavorite(String userId, String menuId);

	void deleteFavorite(String userId, String menuId);
}
