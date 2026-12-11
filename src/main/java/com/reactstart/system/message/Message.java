package com.reactstart.system.message;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /messages 목록의 한 행 (message 테이블 전체 컬럼). @Schema 설명은 auth/LoginRequest 참고.
 * 일시는 'YYYY-MM-DD HH:mm:ss' 문자열 (한국 시간, SQL에서 변환).
 */
public record Message(
		@Schema(description = "메시지 ID (DB 일련번호)", example = "1") long messageId,
		@Schema(description = "메시지 코드 (메시지그룹 영문 대문자 3자리 + 일련번호 4자리)", example = "COM0001") String messageCode,
		@Schema(description = "메시지 언어 (공통코드 LANGUAGE)", example = "ko") String messageLang,
		@Schema(description = "메시지 내용. {0}, {1} ... 자리에 실행 시 값이 들어간다", example = "{0}은(는) 필수값입니다.") String messageContent,
		@Schema(description = "사용여부 Y/N (N이면 화면·서버 메시지에서 빠짐)", example = "Y") String useYn,
		@Schema(description = "생성일시 YYYY-MM-DD HH:mm:ss", example = "2026-12-11 09:30:00") String createdAt,
		@Schema(description = "생성자 ID", example = "admin") String createdBy,
		@Schema(description = "수정일시 YYYY-MM-DD HH:mm:ss", example = "2026-12-11 09:30:00") String updatedAt,
		@Schema(description = "수정자 ID", example = "admin") String updatedBy) {
}
