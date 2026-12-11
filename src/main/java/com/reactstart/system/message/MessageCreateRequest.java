package com.reactstart.system.message;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/**
 * POST /messages 등록 — 요청 본문. 그리드에서 새로 입력한 여러 행을 한 번에 보낸다.
 * 검증은 MessageService.validate (행 번호를 메시지에 넣기 위해 서비스에서 검증) → 필수·길이는 @Schema에 직접 표시한다.
 */
@Schema(description = "메시지 등록 요청 (그리드의 신규 행 목록)")
public record MessageCreateRequest(
		@Schema(description = "등록할 메시지 (1건 이상)", requiredMode = RequiredMode.REQUIRED)
		List<NewMessage> messages) {

	/** 등록할 메시지 한 행. 메시지 ID는 서버(DB)가 매긴다 */
	@Schema(description = "등록할 메시지 한 행. 메시지 ID는 서버가 매긴다")
	public record NewMessage(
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
