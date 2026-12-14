package com.reactstart.purchase.request;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 구매요청 헤더 저장용 SQL 파라미터 (검증·정리를 마친 값). 서비스가 만들어 매퍼에 넘긴다.
 * 날짜는 LocalDate → MyBatis가 DB DATE로 변환. 계약기간이 없으면 null.
 *
 * @param attachId 첨부파일 ID (없으면 '')
 * @param userId   저장하는 사용자 (created_by / updated_by)
 */
public record PurchaseRequestRecord(
		String prNo,
		String prStatus,
		String company,
		String prName,
		String itemType,
		String contractType,
		String reqType,
		String inOut,
		String currency,
		BigDecimal budget,
		LocalDate dueDate,
		LocalDate contractStart,
		LocalDate contractEnd,
		String requesterId,
		String requesterName,
		String reqDept,
		LocalDate reqDate,
		String remark,
		String attachId,
		String userId) {
}
