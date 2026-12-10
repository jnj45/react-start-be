package com.reactstart.master.item;

/**
 * 품목검색 조건 (쿼리스트링 ?itemCode=&itemName=). 두 조건 모두 부분 일치, 대소문자 무시. 빈 값이면 조건 없음
 *
 * 컨트롤러 파라미터를 record로 받으면 같은 이름의 쿼리스트링 값이 생성자로 들어간다 (없는 값은 null).
 */
public record ItemSearch(String itemCode, String itemName) {
}
