package com.reactstart.purchase.request;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 구매요청 상세 (DB 조회 결과). 응답에는 첨부파일을 더해 PurchaseRequestDetailResponse로 보낸다.
 * 날짜 형식 규칙은 PurchaseRequest 참고. @Schema 설명은 auth/LoginRequest 참고.
 *
 * @param requesterId 구매요청자 사용자ID (작성중 건은 본인만 수정 가능)
 * @param approvalNo  결재번호 (상신 전이면 '')
 */
public record PurchaseRequestDetail(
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
		@Schema(description = "결재상태 (공통코드 APPROVAL_STATUS)", example = "NONE") String approvalStatus,
		@Schema(description = "구매요청자 아이디. 작성중 건은 이 사용자만 수정할 수 있다") String requesterId,
		@Schema(description = "회사 (공통코드 COMPANY)", example = "ECBANK") String company,
		@Schema(description = "계약유형 (공통코드 CONTRACT_TYPE)", example = "GENERAL") String contractType,
		@Schema(description = "예산 통화 (공통코드 CURRENCY)", example = "KRW") String currency,
		@Schema(description = "예산 금액") BigDecimal budget,
		@Schema(description = "결재번호 (상신 전이면 '')") String approvalNo,
		@Schema(description = "비고") String remark,
		@Schema(description = "첨부파일 ID (없으면 ''). 첨부파일을 추가로 올릴 때 POST /attachments 에 보낸다") String attachId) {
}
