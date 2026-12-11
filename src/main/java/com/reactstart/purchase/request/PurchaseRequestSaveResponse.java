package com.reactstart.purchase.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** 등록·수정 결과: 구매요청번호 (등록이면 서버가 새로 채번한 번호) */
public record PurchaseRequestSaveResponse(
		@Schema(description = "구매요청번호 (등록이면 서버가 새로 매긴 번호)", example = "PR2026120001") String prNo) {
}
