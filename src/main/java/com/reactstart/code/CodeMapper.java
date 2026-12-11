package com.reactstart.code;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 공통코드 매퍼 (SQL: resources/mapper/code/CodeMapper.xml) */
@Mapper
public interface CodeMapper {

	boolean hasCodeGroup(String groupCode);

	/** @param useYn null이면 전체, 'Y'면 사용 중인 코드만 */
	List<CodeItem> findCodes(String groupCode, String useYn);
}
