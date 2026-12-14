package com.reactstart.common.file;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 첨부파일 매퍼 (SQL: resources/mapper/common/file/AttachmentMapper.xml). MyBatis 매퍼 작성법은 auth/AuthMapper.java 참고.
 * 업무 문서는 자기 테이블의 attach_id 로 첨부파일 묶음을 찾는다 (예: purchase_request.attach_id).
 */
@Mapper
public interface AttachmentMapper {

	/** 사용 중(use_yn = Y)인 파일 목록 (화면용, 순번 순) */
	List<Attachment> findAttachments(String attachId);

	/** 삭제된 파일(N)까지 모든 행 (순번 순) */
	List<AttachmentRecord> findAttachmentRecords(String attachId);

	/** 추가 업로드·삭제 전 확인용. 같은 첨부파일 ID를 동시에 바꾸지 못하게 행을 잠근다 (FOR UPDATE, 트랜잭션 끝까지) */
	List<AttachmentRecord> findAttachmentRecordsForUpdate(String attachId);

	/** 첨부파일 ID가 있는지 (삭제된 파일만 남아 있어도 있음) */
	boolean hasAttachId(String attachId);

	/** @param userId 생성자·수정자 */
	void insertAttachment(AttachmentRecord record, String userId);

	/** 여러 순번의 사용여부를 한 번에 바꾼다 (삭제 = N) */
	void updateUseYn(String attachId, List<Integer> attachSeqs, String useYn, String userId);
}
