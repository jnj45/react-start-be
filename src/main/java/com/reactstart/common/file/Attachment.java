package com.reactstart.common.file;

/**
 * 첨부파일 목록의 한 행 (프론트 features/purchase/request/types.ts 의 Attachment)
 *
 * @param size 파일 크기 (byte)
 */
public record Attachment(String fileId, String fileName, long size) {

	/** attach_file.ref_type 값: 어느 업무 문서의 첨부파일인지 */
	public static final String REF_PURCHASE_REQUEST = "PURCHASE_REQUEST";
}
