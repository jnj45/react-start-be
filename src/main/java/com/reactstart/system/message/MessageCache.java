package com.reactstart.system.message;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 메시지 메모리 캐시. 매번 DB를 읽지 않도록 사용 중(use_yn = 'Y')인 메시지를 언어별로 들고 있는다.
 *
 * [사용]
 *   - 서버 코드: messageCache.resolve("COM0006", "ko", "회사") → "회사은(는) 필수값입니다."
 *   - 프론트: GET /messages/bundle?lang=ko → { "COM0001": "저장되었습니다.", ... } (자리 표시 {0}은 화면이 바꾼다)
 *
 * [갱신 시점]
 *   - 처음 읽을 때 DB에서 한 번에 불러온다 (서버 시작 직후 첫 요청)
 *   - 메시지 등록·수정 트랜잭션이 끝나면 비운다 → 다음 읽기 때 다시 불러온다 (refreshAfterTransaction)
 *   - 관리자가 POST /messages/cache/refresh 를 호출하면 즉시 다시 불러온다 (DB를 직접 고친 경우 등)
 *   ※ 서버를 여러 대로 늘리면 캐시는 서버마다 따로다. 저장한 서버만 갱신되므로 나머지는 refresh 호출이나 재시작이 필요하다.
 *
 * [@Component] 이 클래스를 Spring Bean(앱 전체에서 하나)으로 등록한다 → 서비스는 생성자로 주입받는다 (ReactStartApplication 참고)
 */
@Component
public class MessageCache {

	/** 요청한 언어에 메시지가 없을 때 대신 쓰는 언어 */
	public static final String DEFAULT_LANG = "ko";

	/** 자리 표시 {0}, {1} ... */
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d{1,3})}");

	private final MessageMapper messageMapper;

	/**
	 * 언어 → (메시지 코드 → 내용). null이면 아직 안 불러왔거나 비운 상태.
	 * [volatile] 여러 요청 스레드가 동시에 읽는 필드. 한 스레드가 새 Map으로 바꾸면 다른 스레드도 바로 새 값을 보게 한다.
	 *   Map 자체는 다 만든 뒤 통째로 바꾸고 고치지 않으므로(읽기 전용) 읽을 때 잠금이 필요 없다.
	 */
	private volatile Map<String, Map<String, String>> messagesByLang;

	public MessageCache(MessageMapper messageMapper) {
		this.messageMapper = messageMapper;
	}

	/**
	 * 메시지 코드 → 내용 (자리 표시를 args로 바꿔서).
	 * 그 언어에 없으면 기본 언어(ko), 그래도 없으면 메시지 코드를 그대로 돌려준다 (화면에 코드라도 보이게).
	 */
	public String resolve(String messageCode, String lang, Object... args) {
		Map<String, Map<String, String>> messages = messages();
		String content = messages.getOrDefault(lang, Map.of()).get(messageCode);
		if (content == null) {
			content = messages.getOrDefault(DEFAULT_LANG, Map.of()).get(messageCode);
		}
		return content == null ? messageCode : format(content, args);
	}

	/** 한 언어의 메시지 전체 (코드 순, 읽기 전용). 없는 언어면 빈 Map */
	public Map<String, String> findBundle(String lang) {
		return messages().getOrDefault(lang, Map.of());
	}

	/** DB에서 지금 바로 다시 불러온다 */
	public void refresh() {
		messagesByLang = load();
	}

	/**
	 * 지금 트랜잭션이 끝난 뒤에 캐시를 비운다 (다음 읽기 때 다시 불러옴).
	 * 커밋 전에 비우면 그사이 다른 요청이 옛 내용을 다시 올려 버릴 수 있어서 트랜잭션이 끝난 뒤로 미룬다.
	 * 롤백이어도 비운다: 같은 트랜잭션 안에서 캐시를 읽었다면 커밋 안 된 내용이 올라갔을 수 있기 때문.
	 *
	 * [TransactionSynchronization] 현재 트랜잭션의 커밋·롤백 시점에 실행할 콜백을 등록한다.
	 *   afterCommit: 커밋 직후만 / afterCompletion: 커밋·롤백 모두 끝난 뒤 (status로 구분 가능)
	 */
	public void refreshAfterTransaction() {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			messagesByLang = null; // 트랜잭션 밖이면 바로 비운다
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				messagesByLang = null;
			}
		});
	}

	/**
	 * 캐시가 비어 있으면 불러온다.
	 * [synchronized] 동시에 여러 요청이 빈 캐시를 만나도 DB 로딩은 한 번만 하도록 한 스레드씩 들어가게 한다.
	 *   이미 차 있으면 잠금 없이 바로 돌려준다 (이중 확인: 잠금 전·후 두 번 null 확인).
	 */
	private Map<String, Map<String, String>> messages() {
		Map<String, Map<String, String>> messages = messagesByLang;
		if (messages == null) {
			synchronized (this) {
				messages = messagesByLang;
				if (messages == null) {
					messages = load();
					messagesByLang = messages;
				}
			}
		}
		return messages;
	}

	private Map<String, Map<String, String>> load() {
		Map<String, Map<String, String>> byLang = new HashMap<>();
		for (MessageCacheRecord m : messageMapper.findUsedMessages()) {
			// TreeMap: 키(메시지 코드) 순으로 정렬된 Map → 번들 JSON이 항상 같은 순서로 나간다
			byLang.computeIfAbsent(m.messageLang(), lang -> new TreeMap<>()).put(m.messageCode(), m.messageContent());
		}
		Map<String, Map<String, String>> readOnly = new HashMap<>();
		byLang.forEach((lang, messages) -> readOnly.put(lang, Collections.unmodifiableMap(messages)));
		return Map.copyOf(readOnly);
	}

	/**
	 * {0}, {1} ... 을 args 값으로 바꾼다. 값이 모자라면 자리 표시를 그대로 둔다.
	 * java.text.MessageFormat을 쓰지 않는 이유: 작은따옴표(')를 특수문자로 처리하고(Can't → Cant) 숫자에 천 단위 쉼표를 넣어서
	 * 화면(프론트)의 단순 치환 결과와 달라진다.
	 */
	static String format(String content, Object... args) {
		if (args == null || args.length == 0) {
			return content;
		}
		Matcher matcher = PLACEHOLDER.matcher(content);
		StringBuilder result = new StringBuilder();
		while (matcher.find()) {
			int index = Integer.parseInt(matcher.group(1));
			String value = index < args.length ? String.valueOf(args[index]) : matcher.group();
			// quoteReplacement: 값에 들어 있는 $ 나 \ 를 치환 문법이 아니라 글자로 넣는다
			matcher.appendReplacement(result, Matcher.quoteReplacement(value));
		}
		matcher.appendTail(result);
		return result.toString();
	}
}
