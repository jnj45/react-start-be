package com.reactstart.purchase.request;

import java.math.BigDecimal;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/**
 * POST /purchase-requests 등록, PUT /purchase-requests/{prNo} 수정 — 요청 본문 (프론트 PurchaseRequestSaveRequest)
 *
 * 구매요청자·요청부서는 보내지 않는다 → 서버가 로그인 토큰으로 정한다 (다른 사람 이름으로 등록 방지).
 * reqDate(구매요청일자)는 보내더라도 무시하고 서버의 오늘 날짜로 저장한다.
 * 필수값·날짜 규칙 검증은 PurchaseRequestService.validate (메시지·순서를 프론트 목과 맞추기 위해 서비스에서 검증).
 * → 검증 어노테이션이 없으므로 문서의 필수(REQUIRED)·길이 표시는 validate와 맞춰 @Schema에 직접 적는다. 규칙을 바꾸면 함께 고친다.
 *
 * @param action DRAFT(작성중으로 저장) / REQUEST(구매요청). 다른 값이면 JSON 변환 단계에서 400
 */
@Schema(description = "구매요청 등록·수정 요청. 구매요청자·요청부서·구매요청일자는 서버가 로그인 정보와 오늘 날짜로 정한다")
public record PurchaseRequestSaveRequest(
		@Schema(description = "저장 구분: DRAFT(작성중으로 저장) / REQUEST(구매요청)", requiredMode = RequiredMode.REQUIRED)
		SaveAction action,
		@Schema(description = "회사 (공통코드 COMPANY). 등록 때만 쓰이고 수정 때는 무시", example = "ECBANK", requiredMode = RequiredMode.REQUIRED)
		String company,
		@Schema(description = "구매요청명", maxLength = 200, requiredMode = RequiredMode.REQUIRED)
		String prName,
		@Schema(description = "품목구분 (공통코드 ITEM_TYPE)", example = "GOODS", requiredMode = RequiredMode.REQUIRED)
		String itemType,
		@Schema(description = "계약유형 (공통코드 CONTRACT_TYPE). UNIT_PRICE(단가계약)면 계약기간 필수", example = "GENERAL", requiredMode = RequiredMode.REQUIRED)
		String contractType,
		@Schema(description = "요청구분 (공통코드 REQ_TYPE)", example = "REGULAR", requiredMode = RequiredMode.REQUIRED)
		String reqType,
		@Schema(description = "내/외자 (공통코드 IN_OUT)", example = "DOMESTIC", requiredMode = RequiredMode.REQUIRED)
		String inOut,
		@Schema(description = "예산 통화 (공통코드 CURRENCY)", example = "KRW", requiredMode = RequiredMode.REQUIRED)
		String currency,
		@Schema(description = "예산 금액 (0 이상)", minimum = "0", example = "1000000", requiredMode = RequiredMode.REQUIRED)
		BigDecimal budget,
		@Schema(description = "납품기한 YYYY-MM-DD (오늘 이후)", example = "2026-12-31", requiredMode = RequiredMode.REQUIRED)
		String dueDate,
		@Schema(description = "계약 시작일 YYYY-MM-DD. 단가계약이면 필수(오늘 이후), 아니면 무시")
		String contractStart,
		@Schema(description = "계약 종료일 YYYY-MM-DD. 단가계약이면 필수(시작일 이후), 아니면 무시")
		String contractEnd,
		@Schema(description = "보내도 무시한다 (서버가 오늘 날짜로 저장)")
		String reqDate,
		@Schema(description = "비고 (1,000 Byte 이내)")
		String remark,
		@Schema(description = "첨부파일 ID (POST /attachments 업로드 응답의 attachId). 첨부파일이 없으면 비움. 수정 때 비우면 기존 값 유지")
		String attachId,
		@Schema(description = "구매요청품목 (1건 이상)", requiredMode = RequiredMode.REQUIRED)
		List<SaveItem> items) {

	/** [enum] 정해진 값만 가질 수 있는 타입. JSON 문자열 "DRAFT" ↔ SaveAction.DRAFT 자동 변환 (문서에도 값 목록이 자동으로 나온다) */
	public enum SaveAction {
		DRAFT, REQUEST
	}

	/** 저장할 품목 한 행. 순번·구매진행상태는 서버가 정한다 */
	@Schema(description = "저장할 구매요청품목. 순번·구매진행상태는 서버가 정한다")
	public record SaveItem(
			@Schema(description = "품목코드", example = "001019", requiredMode = RequiredMode.REQUIRED) String itemCode,
			@Schema(description = "품목명", requiredMode = RequiredMode.REQUIRED) String itemName,
			@Schema(description = "규격") String spec,
			@Schema(description = "신청단위") String reqUnit,
			@Schema(description = "발주단위") String orderUnit,
			@Schema(description = "최소발주수량 (없으면 0)") BigDecimal minOrderQty,
			@Schema(description = "발주환산수량 (없으면 1)") BigDecimal orderConvQty,
			@Schema(description = "요청수량 (0보다 커야 함)", example = "1", requiredMode = RequiredMode.REQUIRED) BigDecimal qty,
			@Schema(description = "납품장소", requiredMode = RequiredMode.REQUIRED) String deliveryPlace,
			@Schema(description = "모델") String model,
			@Schema(description = "비고") String remark) {
	}
}
