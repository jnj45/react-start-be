package com.reactstart.system.message;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/**
 * POST /messages 저장 — 요청 본문. 그리드의 신규 행과 수정 행을 한 번에 보낸다.
 *   - messageId 없음(null) → 등록 (ID는 서버(DB)가 매김)
 *   - messageId 있음       → 그 메시지를 수정 (코드·언어도 바꿀 수 있음)
 * 검증은 MessageService.validate (행 번호를 메시지에 넣기 위해 서비스에서 검증) → 필수·길이는 @Schema에 직접 표시한다.
 */
@Schema(description = "메시지 저장 요청 (그리드의 신규·수정 행 목록). messageId가 없으면 등록, 있으면 수정")
public record MessageSaveRequest(
		@Schema(description = "저장할 메시지 (1건 이상)", requiredMode = RequiredMode.REQUIRED)
		List<SaveMessage> messages) {

	/** 저장할 메시지 한 행 */
	@Schema(description = "저장할 메시지 한 행. messageId가 없으면 등록, 있으면 수정")
	public record SaveMessage(
			@Schema(description = "메시지 ID. 신규 행은 비우고(null), 수정 행은 목록 조회의 messageId", example = "1")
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
