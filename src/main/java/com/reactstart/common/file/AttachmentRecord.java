package com.reactstart.common.file;

/**
 * attachment 테이블 한 행 (내부용: 저장·다운로드·순번 계산). 화면에 나가는 값은 Attachment
 *
 * @param svrFileName 저장 파일명 (첨부파일ID + 순번 2자리 + .확장자)
 * @param svrFilePath base 디렉토리 아래 저장 경로 (업로드 년월 YYYYMM)
 * @param useYn       Y = 사용, N = 삭제됨 (실제 파일은 남아 있다)
 */
public record AttachmentRecord(
		String attachId,
		int attachSeq,
		String orgFileName,
		String svrFileName,
		String svrFilePath,
		long fileSize,
		String useYn) {

	public boolean isUsed() {
		return "Y".equals(useYn);
	}

	public Attachment toAttachment() {
		return new Attachment(attachId, attachSeq, orgFileName, fileSize);
	}
}
