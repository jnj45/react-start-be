package com.reactstart.common.file;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * attachment 테이블 한 행 = 첨부파일 목록의 한 항목 (프론트 features/purchase/request/types.ts 의 Attachment). @Schema 설명은 auth/LoginRequest 참고.
 *
 * @param size 파일 크기 (byte)
 */
public record Attachment(
		@Schema(description = "파일 ID") String fileId,
		@Schema(description = "파일명") String fileName,
		@Schema(description = "파일 크기 (byte)") long size) {

	/** attachment.ref_type 값: 어느 업무 문서의 첨부파일인지 */
	public static final String REF_PURCHASE_REQUEST = "PURCHASE_REQUEST";
}
