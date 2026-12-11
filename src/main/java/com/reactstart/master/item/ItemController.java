package com.reactstart.master.item;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 품목 마스터 API (프론트 features/master/item/api.ts — 품목검색 공통팝업). API 문서 어노테이션은 auth/AuthController.java 상단 참고.
 *   GET /items?itemCode=&itemName=
 */
@Tag(name = "품목", description = "품목 마스터 (품목검색 공통팝업)")
@RestController
public class ItemController {

	private final ItemService itemService;

	public ItemController(ItemService itemService) {
		this.itemService = itemService;
	}

	@Operation(summary = "품목 검색", description = "품목코드·품목명 부분 일치(대소문자 무시). 조건이 모두 비어 있으면 전체")
	@GetMapping("/items")
	public List<Item> search(ItemSearch search) {
		return itemService.search(search);
	}
}
