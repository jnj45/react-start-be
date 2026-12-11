package com.reactstart.system.message;

/**
 * 메시지 저장용 SQL 파라미터 (앞뒤 공백을 정리한 값). 서비스가 만들어 매퍼에 넘긴다.
 *
 * @param messageId 등록이면 null (DB가 매김), 수정이면 대상 ID
 * @param userId    저장하는 사용자 (created_by / updated_by)
 */
public record MessageRecord(
		Long messageId,
		String messageCode,
		String messageLang,
		String messageContent,
		String useYn,
		String userId) {

	/** 같은 메시지인지 비교하는 키 (코드 + 언어). 코드에는 '/'가 올 수 없어 구분자로 쓴다 */
	String codeLangKey() {
		return messageCode + "/" + messageLang;
	}
}
