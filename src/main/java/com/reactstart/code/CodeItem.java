package com.reactstart.code;

/**
 * 공통코드 한 건 (프론트 shared/api/codes.ts 의 CodeItem)
 *
 * @param useYn 사용여부. N은 새로 선택할 수는 없지만 기존 데이터 표시에는 필요
 */
public record CodeItem(String code, String name, String useYn) {
}
