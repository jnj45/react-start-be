package com.reactstart.master.item;

import java.util.List;
import com.reactstart.common.sql.SqlSearch;
import org.springframework.stereotype.Service;

/** 품목 마스터 조회 */
@Service
public class ItemService {

	private final ItemMapper itemMapper;

	public ItemService(ItemMapper itemMapper) {
		this.itemMapper = itemMapper;
	}

	public List<Item> search(ItemSearch search) {
		return itemMapper.search(SqlSearch.contains(search.itemCode()), SqlSearch.contains(search.itemName()));
	}
}
