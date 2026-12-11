package com.reactstart.system.message;

import io.swagger.v3.oas.annotations.media.Schema;

/** 저장 결과: 등록·수정한 건수 */
public record MessageSaveResponse(
		@Schema(description = "등록한 메시지 건수", example = "2") int createdCount,
		@Schema(description = "수정한 메시지 건수", example = "1") int updatedCount) {
}
