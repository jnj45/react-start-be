package com.reactstart.common.file;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 첨부파일 목록의 한 항목 (화면에 나가는 값. 사용 중(use_yn = Y)인 파일만). @Schema 설명은 auth/LoginRequest 참고.
 * 서버 파일명·경로는 내부 정보라 내보내지 않는다 → 전체 컬럼은 AttachmentRecord
 *
 * @param fileSize 파일 크기 (byte)
 */
public record Attachment(
		@Schema(description = "첨부파일 ID", example = "0f8b5c1e-3c2a-4b7e-9d41-6a2f1e8c9b30") String attachId,
		@Schema(description = "첨부파일 순번 (1~99). 다운로드·삭제 때 파일을 가리키는 값", example = "1") int attachSeq,
		@Schema(description = "원 파일명 (사용자가 올린 파일명)", example = "견적서.pdf") String orgFileName,
		@Schema(description = "파일 크기 (byte)", example = "482133") long fileSize) {
}
