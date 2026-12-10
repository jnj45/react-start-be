package com.reactstart.common.docno;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/**
 * 문서번호 채번: 문서종류 + 년월(YYYYMM) + 그 달의 일련번호 4자리. 예) PR2026120016
 * 호출하는 서비스의 트랜잭션 안에서 실행되므로, 저장이 실패해 롤백되면 번호도 되돌아간다.
 */
@Component
public class DocNoGenerator {

	private static final DateTimeFormatter YYYYMM = DateTimeFormatter.ofPattern("yyyyMM");

	private final DocNoMapper docNoMapper;

	public DocNoGenerator(DocNoMapper docNoMapper) {
		this.docNoMapper = docNoMapper;
	}

	public String next(String docType, LocalDate date) {
		String yyyymm = date.format(YYYYMM);
		int seq = docNoMapper.nextSeq(docType, yyyymm);
		return docType + yyyymm + String.format("%04d", seq);
	}
}
