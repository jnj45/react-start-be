package com.reactstart.purchase.request;

import java.math.BigDecimal;

/**
 * GET /purchase-requests/{prNo}/items 품목의 한 행 (프론트 types.ts 의 PurchaseRequestItem)
 * 저장할 때도 같은 모양으로 매퍼에 넘긴다 (PurchaseRequestService.toItems).
 *
 * @param progressStatus 구매진행상태 (표시용 이름. 예: 작성중, 구매요청)
 * @param qty            요청수량
 */
public record PurchaseRequestItem(
		int seq,
		String progressStatus,
		String itemCode,
		String itemName,
		String spec,
		String reqUnit,
		String orderUnit,
		BigDecimal minOrderQty,
		BigDecimal orderConvQty,
		BigDecimal qty,
		String deliveryPlace,
		String model,
		String remark) {
}
