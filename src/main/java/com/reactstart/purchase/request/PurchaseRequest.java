package com.reactstart.purchase.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /purchase-requests 목록의 한 행 (프론트 types.ts 의 PurchaseRequest). @Schema 설명은 auth/LoginRequest 참고.
 * 날짜는 'YYYY-MM-DD' 문자열, 값이 없으면 '' (프론트 타입이 string이므로 null 대신 빈 문자열. SQL에서 변환)
 * 코드 필드(prStatus 등)는 공통코드 값 — 화면이 코드명으로 바꿔 표시한다.
 */
public record PurchaseRequest(
		@Schema(description = "구매요청번호", example = "PR2026120001") String prNo,
		@Schema(description = "구매요청상태 (공통코드 PR_STATUS)", example = "DRAFT") String prStatus,
		@Schema(description = "품목구분 (공통코드 ITEM_TYPE)", example = "GOODS") String itemType,
		@Schema(description = "요청구분 (공통코드 REQ_TYPE)", example = "REGULAR") String reqType,
		@Schema(description = "구매요청명") String prName,
		@Schema(description = "납품기한 YYYY-MM-DD", example = "2026-12-31") String dueDate,
		@Schema(description = "계약 시작일 YYYY-MM-DD (단가계약만, 없으면 '')") String contractStart,
		@Schema(description = "계약 종료일 YYYY-MM-DD (단가계약만, 없으면 '')") String contractEnd,
		@Schema(description = "내/외자 (공통코드 IN_OUT)", example = "DOMESTIC") String inOut,
		@Schema(description = "요청부서명") String reqDept,
		@Schema(description = "구매요청자명") String requester,
		@Schema(description = "구매요청일자 YYYY-MM-DD", example = "2026-12-01") String reqDate,
		@Schema(description = "구매담당자명 (없으면 '')") String buyer,
		@Schema(description = "접수일자 YYYY-MM-DD (없으면 '')") String receiptDate,
		@Schema(description = "결재상태 (공통코드 APPROVAL_STATUS)", example = "NONE") String approvalStatus) {
}
