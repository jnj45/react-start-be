package com.reactstart.purchase.request;

import java.time.LocalDate;
import com.reactstart.common.sql.SqlSearch;

/**
 * 목록 조회 SQL 파라미터 (검증·변환을 마친 검색조건). 매퍼 XML의 #{이름}, <if test="이름 != null"> 에 쓰인다.
 * 코드 조건은 일치 값, 문자 조건은 LIKE 패턴. 빈 조건은 null → SQL에서 조건 생략.
 */
public record PurchaseRequestQuery(
		LocalDate reqDateFrom,
		LocalDate reqDateTo,
		String company,
		String prStatus,
		String itemType,
		String reqType,
		String approvalStatus,
		String requesterLike,
		String reqDeptLike,
		String buyerLike,
		String prNoLike,
		String prNameLike,
		String itemNameLike) {

	static PurchaseRequestQuery of(PurchaseRequestSearch s, LocalDate from, LocalDate to) {
		return new PurchaseRequestQuery(
				from,
				to,
				SqlSearch.exact(s.company()),
				SqlSearch.exact(s.prStatus()),
				SqlSearch.exact(s.itemType()),
				SqlSearch.exact(s.reqType()),
				SqlSearch.exact(s.approvalStatus()),
				SqlSearch.contains(s.requester()),
				SqlSearch.contains(s.reqDept()),
				SqlSearch.contains(s.buyer()),
				SqlSearch.contains(s.prNo()),
				SqlSearch.contains(s.prName()),
				SqlSearch.contains(s.itemName()));
	}
}
