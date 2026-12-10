package com.reactstart.purchase.request;

/**
 * GET /purchase-requests 목록의 한 행 (프론트 types.ts 의 PurchaseRequest)
 * 날짜는 'YYYY-MM-DD' 문자열, 값이 없으면 '' (프론트 타입이 string이므로 null 대신 빈 문자열. SQL에서 변환)
 * 코드 필드(prStatus 등)는 공통코드 값 — 화면이 코드명으로 바꿔 표시한다.
 */
public record PurchaseRequest(
		String prNo,
		String prStatus,
		String itemType,
		String reqType,
		String prName,
		String dueDate,
		String contractStart,
		String contractEnd,
		String inOut,
		String reqDept,
		String requester,
		String reqDate,
		String buyer,
		String receiptDate,
		String approvalStatus) {
}
