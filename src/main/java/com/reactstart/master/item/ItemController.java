package com.reactstart.master.item;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 품목 마스터 API (프론트 features/master/item/api.ts — 품목검색 공통팝업)
 *   GET /items?itemCode=&itemName=
 */
@RestController
public class ItemController {

	private final ItemService itemService;

	public ItemController(ItemService itemService) {
		this.itemService = itemService;
	}

	@GetMapping("/items")
	public List<Item> search(ItemSearch search) {
		return itemService.search(search);
	}
}
