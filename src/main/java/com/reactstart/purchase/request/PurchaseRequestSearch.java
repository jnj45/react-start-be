package com.reactstart.purchase.request;

/**
 * GET /purchase-requests 검색조건 (쿼리스트링). 프론트 features/purchase/request/api.ts 가 보내는 이름 그대로.
 *
 * - reqDateFrom/reqDateTo: 필수, From ≤ To, 1년 이내 (서비스에서 검증)
 * - 코드 조건(company, prStatus, itemType, reqType, approvalStatus): 값이 있으면 일치, ''(전체)면 조건 없음
 * - 문자 조건(requester, reqDept, buyer, prNo, prName): 부분 일치, 대소문자 무시
 * - itemName: 품목 중 하나라도 품목명에 포함되면 조회
 */
public record PurchaseRequestSearch(
		String reqDateFrom,
		String reqDateTo,
		String company,
		String prStatus,
		String itemType,
		String reqType,
		String approvalStatus,
		String requester,
		String reqDept,
		String buyer,
		String prNo,
		String prName,
		String itemName) {
}
