package com.reactstart.system.message;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 메시지 매퍼 (SQL: resources/mapper/system/message/MessageMapper.xml) */
@Mapper
public interface MessageMapper {

	List<Message> search(MessageQuery query);

	/** 캐시용: 사용여부 Y인 메시지 전체 */
	List<MessageCacheRecord> findUsedMessages();

	boolean hasMessageId(long messageId);

	/**
	 * 같은 코드·언어의 메시지가 이미 있는지
	 * @param excludeIds 비교에서 뺄 메시지 ID (수정 중인 행들). 등록이면 빈 목록
	 */
	boolean hasMessage(String messageCode, String messageLang, List<Long> excludeIds);

	void insertMessages(List<MessageRecord> messages);

	void updateMessage(MessageRecord message);
}
