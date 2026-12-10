package com.reactstart.purchase.request;

import java.math.BigDecimal;

/**
 * 구매요청 상세 (DB 조회 결과). 응답에는 첨부파일을 더해 PurchaseRequestDetailResponse로 보낸다.
 * 날짜 형식 규칙은 PurchaseRequest 참고.
 *
 * @param requesterId 구매요청자 사용자ID (작성중 건은 본인만 수정 가능)
 * @param approvalNo  결재번호 (상신 전이면 '')
 */
public record PurchaseRequestDetail(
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
		String approvalStatus,
		String requesterId,
		String company,
		String contractType,
		String currency,
		BigDecimal budget,
		String approvalNo,
		String remark) {
}
