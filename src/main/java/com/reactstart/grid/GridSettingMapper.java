package com.reactstart.grid;

import org.apache.ibatis.annotations.Mapper;

/** 그리드 개인화 설정 매퍼 (SQL: resources/mapper/grid/GridSettingMapper.xml) */
@Mapper
public interface GridSettingMapper {

	/** 저장된 layout(JSON 배열 문자열). 없으면 null */
	String findLayout(String userId, String gridId);

	void upsertLayout(String userId, String gridId, String layoutJson);

	void deleteLayout(String userId, String gridId);
}
