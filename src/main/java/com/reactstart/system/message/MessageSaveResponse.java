package com.reactstart.system.message;

import io.swagger.v3.oas.annotations.media.Schema;

/** 등록·수정 결과: 저장한 건수 */
public record MessageSaveResponse(
		@Schema(description = "저장한 메시지 건수", example = "2") int savedCount) {
}
