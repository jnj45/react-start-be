package com.reactstart.code;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 공통코드 한 건 (프론트 shared/api/codes.ts 의 CodeItem). @Schema 설명은 auth/LoginRequest 참고.
 *
 * @param useYn 사용여부. N은 새로 선택할 수는 없지만 기존 데이터 표시에는 필요
 */
public record CodeItem(
		@Schema(description = "코드값", example = "DRAFT") String code,
		@Schema(description = "코드명", example = "작성중") String name,
		@Schema(description = "사용여부. N은 새로 선택할 수 없지만 기존 데이터 표시에는 필요", allowableValues = {"Y", "N"})
		String useYn) {
}
