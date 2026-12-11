package com.reactstart.common.file;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 첨부파일 매퍼 (SQL: resources/mapper/common/file/AttachmentMapper.xml). MyBatis 매퍼 작성법은 auth/AuthMapper.java 참고.
 * 업무 문서는 ref_type(문서 종류) + ref_id(문서 번호)로 자기 첨부파일을 찾는다.
 */
@Mapper
public interface AttachmentMapper {

	List<Attachment> findAttachments(String refType, String refId);
}
