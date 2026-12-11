package com.reactstart.common.docno;

import org.apache.ibatis.annotations.Mapper;

/** 문서번호 채번 매퍼 (SQL: resources/mapper/common/docno/DocNoMapper.xml) */
@Mapper
public interface DocNoMapper {

	/** 문서종류·년월의 다음 일련번호 (없으면 1부터). DB가 한 문장으로 증가시키므로 동시에 요청해도 겹치지 않는다 */
	int nextSeq(String docType, String yyyymm);
}
