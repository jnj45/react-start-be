package com.reactstart.purchase.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /purchase-requests 검색조건 (쿼리스트링). 프론트 features/purchase/request/api.ts 가 보내는 이름 그대로.
 * 문서에는 필드가 쿼리 파라미터로 하나씩 펼쳐져 나온다 (master/item/ItemSearch 참고).
 *
 * - reqDateFrom/reqDateTo: 필수, From ≤ To, 1년 이내 (서비스에서 검증)
 * - 코드 조건(company, prStatus, itemType, reqType, approvalStatus): 값이 있으면 일치, ''(전체)면 조건 없음
 * - 문자 조건(requester, reqDept, buyer, prNo, prName): 부분 일치, 대소문자 무시
 * - itemName: 품목 중 하나라도 품목명에 포함되면 조회
 */
public record PurchaseRequestSearch(
		@Schema(description = "구매요청일자 시작 YYYY-MM-DD", example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED)
		String reqDateFrom,
		@Schema(description = "구매요청일자 끝 YYYY-MM-DD (시작일부터 1년 이내)", example = "2026-12-31", requiredMode = Schema.RequiredMode.REQUIRED)
		String reqDateTo,
		@Schema(description = "회사 (공통코드 COMPANY). 빈 값이면 전체") String company,
		@Schema(description = "구매요청상태 (공통코드 PR_STATUS). 빈 값이면 전체") String prStatus,
		@Schema(description = "품목구분 (공통코드 ITEM_TYPE). 빈 값이면 전체") String itemType,
		@Schema(description = "요청구분 (공통코드 REQ_TYPE). 빈 값이면 전체") String reqType,
		@Schema(description = "결재상태 (공통코드 APPROVAL_STATUS). 빈 값이면 전체") String approvalStatus,
		@Schema(description = "구매요청자명 (부분 일치)") String requester,
		@Schema(description = "요청부서명 (부분 일치)") String reqDept,
		@Schema(description = "구매담당자명 (부분 일치)") String buyer,
		@Schema(description = "구매요청번호 (부분 일치)") String prNo,
		@Schema(description = "구매요청명 (부분 일치)") String prName,
		@Schema(description = "품목명. 품목 중 하나라도 포함하면 조회 (부분 일치)") String itemName) {
}
