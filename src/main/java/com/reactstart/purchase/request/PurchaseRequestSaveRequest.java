package com.reactstart.purchase.request;

import java.math.BigDecimal;
import java.util.List;

/**
 * POST /purchase-requests 등록, PUT /purchase-requests/{prNo} 수정 — 요청 본문 (프론트 PurchaseRequestSaveRequest)
 *
 * 구매요청자·요청부서는 보내지 않는다 → 서버가 로그인 토큰으로 정한다 (다른 사람 이름으로 등록 방지).
 * reqDate(구매요청일자)는 보내더라도 무시하고 서버의 오늘 날짜로 저장한다.
 * 필수값·날짜 규칙 검증은 PurchaseRequestService.validate (메시지·순서를 프론트 목과 맞추기 위해 서비스에서 검증).
 *
 * @param action DRAFT(작성중으로 저장) / REQUEST(구매요청). 다른 값이면 JSON 변환 단계에서 400
 */
public record PurchaseRequestSaveRequest(
		SaveAction action,
		String company,
		String prName,
		String itemType,
		String contractType,
		String reqType,
		String inOut,
		String currency,
		BigDecimal budget,
		String dueDate,
		String contractStart,
		String contractEnd,
		String reqDate,
		String remark,
		List<SaveItem> items) {

	/** [enum] 정해진 값만 가질 수 있는 타입. JSON 문자열 "DRAFT" ↔ SaveAction.DRAFT 자동 변환 */
	public enum SaveAction {
		DRAFT, REQUEST
	}

	/** 저장할 품목 한 행. 순번·구매진행상태는 서버가 정한다 */
	public record SaveItem(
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
}
