package com.reactstart.common.file;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * POST /attachments 업로드 응답: 첨부파일 ID와 그 ID의 사용 중인 파일 전체 목록 (이번에 올린 파일 포함)
 * 화면은 attachId를 업무 문서 저장 요청(예: 구매요청 attachId)에 담아 보낸다.
 */
@Schema(description = "첨부파일 업로드 결과")
public record AttachmentUploadResponse(
		@Schema(description = "첨부파일 ID (신규 업로드면 새로 매긴 값)", example = "0f8b5c1e-3c2a-4b7e-9d41-6a2f1e8c9b30") String attachId,
		@Schema(description = "사용 중인 첨부파일 전체 목록 (순번 순)") List<Attachment> attachments) {
}
