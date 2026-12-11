package com.reactstart.master.item;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 품목검색 조건 (쿼리스트링 ?itemCode=&itemName=). 두 조건 모두 부분 일치, 대소문자 무시. 빈 값이면 조건 없음
 *
 * 컨트롤러 파라미터를 record로 받으면 같은 이름의 쿼리스트링 값이 생성자로 들어간다 (없는 값은 null).
 * 문서에는 필드가 쿼리 파라미터로 하나씩 펼쳐져 나오고, @Schema 설명이 파라미터 설명이 된다.
 */
public record ItemSearch(
		@Schema(description = "품목코드 (부분 일치)") String itemCode,
		@Schema(description = "품목명 (부분 일치, 대소문자 무시)") String itemName) {
}
