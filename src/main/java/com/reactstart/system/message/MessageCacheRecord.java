package com.reactstart.system.message;

/** 캐시에 올리는 메시지 한 건 (사용 중인 메시지만. MessageMapper.findUsedMessages) */
public record MessageCacheRecord(String messageCode, String messageLang, String messageContent) {
}
