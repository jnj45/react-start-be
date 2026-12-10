package com.reactstart.common.sql;

/**
 * 검색조건 값 변환 (부분 일치 LIKE / ILIKE 패턴, 빈 값 → 조건 생략).
 *
 * 사용자가 입력한 %, _ 는 SQL에서 "아무 글자"를 뜻하므로 그대로 넣으면 의도와 다른 결과가 나온다.
 * → \ 로 이스케이프한 뒤 앞뒤에 % 를 붙인다. (PostgreSQL LIKE의 기본 이스케이프 문자는 \)
 * 매퍼 XML에서는 {@code AND item_name ILIKE #{itemName}} 처럼 쓴다 (ILIKE: 대소문자 무시).
 */
public final class SqlSearch {

	private SqlSearch() {
	}

	/** 포함 검색 패턴. 빈 값이면 null → 매퍼의 {@code <if test="x != null">} 로 조건 생략 */
	public static String contains(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return null;
		}
		String escaped = keyword.trim()
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
		return "%" + escaped + "%";
	}

	/** 일치 검색 값. 빈 값('' = 전체)이면 null → 조건 생략 */
	public static String exact(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
