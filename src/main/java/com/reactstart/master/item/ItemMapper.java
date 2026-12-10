package com.reactstart.master.item;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 품목 마스터 매퍼 (SQL: resources/mapper/master/item/ItemMapper.xml) */
@Mapper
public interface ItemMapper {

	/** @param itemCodeLike, itemNameLike LIKE 패턴(SqlSearch.contains). null이면 조건 없음 */
	List<Item> search(String itemCodeLike, String itemNameLike);
}
