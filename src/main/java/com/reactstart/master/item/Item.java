package com.reactstart.master.item;

import java.math.BigDecimal;

/**
 * GET /items 품목검색 결과의 한 행 (프론트 features/master/item/types.ts 의 Item)
 * 수량은 소수가 있을 수 있어 BigDecimal (double은 0.1 + 0.2 같은 계산 오차가 있어 금액·수량에 쓰지 않는다)
 *
 * @param minOrderQty  최소발주수량
 * @param orderConvQty 발주환산수량 (신청단위 1개가 발주단위로 몇 개인지)
 */
public record Item(
		String itemCode,
		String itemName,
		String spec,
		String reqUnit,
		String orderUnit,
		BigDecimal minOrderQty,
		BigDecimal orderConvQty) {
}
