package com.reactstart.system.message;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/**
 * PUT /messages 수정 — 요청 본문. 그리드에서 수정한 여러 행을 한 번에 보낸다 (메시지 ID로 대상을 찾는다).
 * 메시지 코드·언어도 바꿀 수 있고, 바꾼 결과가 다른 메시지와 겹치면 409.
 */
@Schema(description = "메시지 수정 요청 (그리드의 수정 행 목록)")
public record MessageUpdateRequest(
		@Schema(description = "수정할 메시지 (1건 이상)", requiredMode = RequiredMode.REQUIRED)
		List<ChangedMessage> messages) {

	@Schema(description = "수정할 메시지 한 행")
	public record ChangedMessage(
			@Schema(description = "메시지 ID (목록 조회의 messageId)", example = "1", requiredMode = RequiredMode.REQUIRED)
			Long messageId,
			@Schema(description = "메시지 코드 (영문 대문자 3자리 + 숫자 4자리)", example = "COM0001", pattern = MessageService.MESSAGE_CODE_REGEX,
					requiredMode = RequiredMode.REQUIRED)
			String messageCode,
			@Schema(description = "메시지 언어 (공통코드 LANGUAGE)", example = "ko", requiredMode = RequiredMode.REQUIRED)
			String messageLang,
			@Schema(description = "메시지 내용. {0}, {1} ... 자리 표시 가능", example = "{0}은(는) 필수값입니다.",
					maxLength = MessageService.MESSAGE_CONTENT_MAX, requiredMode = RequiredMode.REQUIRED)
			String messageContent,
			@Schema(description = "사용여부", allowableValues = {"Y", "N"}, example = "Y", requiredMode = RequiredMode.REQUIRED)
			String useYn) {
	}
}
