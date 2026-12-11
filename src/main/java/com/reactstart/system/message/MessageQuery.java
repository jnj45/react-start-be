package com.reactstart.system.message;

import com.reactstart.common.sql.SqlSearch;

/** 목록 조회 SQL 파라미터. 부분 일치 검색어는 LIKE 패턴(이스케이프 완료), 빈 값은 null → SQL에서 조건 생략 */
public record MessageQuery(String messageCodeLike, String messageContentLike) {

	static MessageQuery of(MessageSearch s) {
		return new MessageQuery(SqlSearch.contains(s.messageCode()), SqlSearch.contains(s.messageContent()));
	}
}
