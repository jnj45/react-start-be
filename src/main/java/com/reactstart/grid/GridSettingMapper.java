package com.reactstart.grid;

import org.apache.ibatis.annotations.Mapper;

/** 그리드 개인화 설정 매퍼 (SQL: resources/mapper/grid/GridSettingMapper.xml) */
@Mapper
public interface GridSettingMapper {

	/** 저장된 layout(JSON 배열 문자열). 없으면 null */
	String findLayout(String userId, String gridId);

	/** 없으면 등록, 있으면 수정 (SQL은 INSERT … ON CONFLICT DO UPDATE지만 이름은 업무 동사 save로 짓는다) */
	void saveLayout(String userId, String gridId, String layoutJson);

	void deleteLayout(String userId, String gridId);
}
