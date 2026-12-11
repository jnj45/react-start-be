package com.reactstart.system.message;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /messages 검색조건 (쿼리스트링). 둘 다 부분 일치·대소문자 무시, 빈 값이면 조건 없음.
 * 쿼리스트링 record 작성법은 purchase/request/PurchaseRequestSearch 참고.
 */
public record MessageSearch(
		@Schema(description = "메시지 코드 (부분 일치)", example = "COM") String messageCode,
		@Schema(description = "메시지 내용 (부분 일치)", example = "필수") String messageContent) {
}
