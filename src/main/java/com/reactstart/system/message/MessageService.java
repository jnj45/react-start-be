package com.reactstart.system.message;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import com.reactstart.code.CodeItem;
import com.reactstart.code.CodeMapper;
import com.reactstart.common.error.ApiException;
import com.reactstart.common.security.LoginUser;
import com.reactstart.system.message.MessageCreateRequest.NewMessage;
import com.reactstart.system.message.MessageUpdateRequest.ChangedMessage;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 메시지관리 (시스템관리 > 기본정보관리 > 메시지관리)
 *
 * 권한: 조회·등록·수정·캐시 갱신은 시스템 관리자(ADMIN)만 (403). 메시지 번들 조회는 로그인 사용자 누구나.
 * 등록·수정 (그리드의 여러 행을 한 번에, 하나라도 틀리면 전체 저장 안 함)
 *   - 필수: 메시지 코드·언어·내용·사용여부
 *   - 메시지 코드: 영문 대문자 3자리(메시지그룹) + 숫자 4자리. 예) COM0001
 *   - 언어: 공통코드 LANGUAGE 값, 내용: 255자 이내, 사용여부: Y/N
 *   - 코드 + 언어는 중복 불가 (요청 안에서도, DB와도) → 409 "메시지 코드와 언어가 중복되었습니다."
 *   - 수정은 메시지 ID로 대상을 찾고, 코드·언어도 바꿀 수 있다
 * 저장 트랜잭션이 끝나면 메시지 캐시를 비운다 (MessageCache 상단 참고)
 */
@Service
public class MessageService {

	/** 메시지 코드 형식 (요청 record의 @Schema pattern에도 쓰려고 public 상수) */
	public static final String MESSAGE_CODE_REGEX = "^[A-Z]{3}[0-9]{4}$";
	public static final int MESSAGE_CONTENT_MAX = 255;

	private static final Pattern MESSAGE_CODE_PATTERN = Pattern.compile(MESSAGE_CODE_REGEX);
	private static final String LANGUAGE_GROUP = "LANGUAGE";
	private static final String DUPLICATE_MESSAGE = "메시지 코드와 언어가 중복되었습니다.";

	private final MessageMapper messageMapper;
	private final CodeMapper codeMapper;
	private final MessageCache messageCache;

	public MessageService(MessageMapper messageMapper, CodeMapper codeMapper, MessageCache messageCache) {
		this.messageMapper = messageMapper;
		this.codeMapper = codeMapper;
		this.messageCache = messageCache;
	}

	public List<Message> search(LoginUser user, MessageSearch search) {
		requireAdmin(user);
		return messageMapper.search(MessageQuery.of(search));
	}

	@Transactional
	public MessageSaveResponse create(LoginUser user, MessageCreateRequest request) {
		requireAdmin(user);
		List<NewMessage> rows = requireRows(request == null ? null : request.messages());
		List<MessageRecord> records = new ArrayList<>();
		for (NewMessage row : rows) {
			records.add(toRecord(null, row.messageCode(), row.messageLang(), row.messageContent(), row.useYn(), user));
		}
		validate(records);
		requireNoDuplicate(records, List.of());

		try {
			messageMapper.insertMessages(records);
		} catch (DuplicateKeyException e) {
			// 위에서 확인한 뒤 다른 사용자가 같은 코드·언어를 먼저 저장한 경우 (유니크 인덱스 ix_message_code_lang 위반)
			throw ApiException.conflict(DUPLICATE_MESSAGE);
		}
		messageCache.refreshAfterTransaction();
		return new MessageSaveResponse(records.size());
	}

	@Transactional
	public MessageSaveResponse update(LoginUser user, MessageUpdateRequest request) {
		requireAdmin(user);
		List<ChangedMessage> rows = requireRows(request == null ? null : request.messages());
		List<MessageRecord> records = new ArrayList<>();
		Set<Long> ids = new HashSet<>();
		for (int i = 0; i < rows.size(); i++) {
			ChangedMessage row = rows.get(i);
			if (row.messageId() == null) {
				throw ApiException.badRequest(rowLabel(i) + "메시지 ID가 없습니다.");
			}
			if (!ids.add(row.messageId())) {
				throw ApiException.badRequest(rowLabel(i) + "메시지가 이미 앞 행에 있습니다. 같은 메시지는 한 번만 수정할 수 있습니다.");
			}
			records.add(toRecord(row.messageId(), row.messageCode(), row.messageLang(), row.messageContent(), row.useYn(), user));
		}
		validate(records);
		for (int i = 0; i < records.size(); i++) {
			if (!messageMapper.hasMessageId(records.get(i).messageId())) {
				throw ApiException.notFound(rowLabel(i) + "메시지를 찾을 수 없습니다.");
			}
		}
		// 이번에 함께 수정하는 행끼리는 요청 안에서 비교하므로 DB 비교에서는 뺀다 (두 행의 코드를 맞바꾸는 경우 등)
		requireNoDuplicate(records, List.copyOf(ids));

		try {
			records.forEach(messageMapper::updateMessage);
		} catch (DuplicateKeyException e) {
			throw ApiException.conflict(DUPLICATE_MESSAGE);
		}
		messageCache.refreshAfterTransaction();
		return new MessageSaveResponse(records.size());
	}

	public void refreshCache(LoginUser user) {
		requireAdmin(user);
		messageCache.refresh();
	}

	/** 화면용 메시지 묶음 (사용 중인 메시지만, 코드 → 내용). 로그인 사용자 누구나 */
	public Map<String, String> findMessageBundle(String lang) {
		if (isBlank(lang)) {
			throw ApiException.badRequest("언어를 입력하세요.");
		}
		return messageCache.findBundle(lang.trim());
	}

	private static void requireAdmin(LoginUser user) {
		if (!user.isAdmin()) {
			throw ApiException.forbidden("시스템 관리자만 사용할 수 있습니다.");
		}
	}

	/** [제네릭 메서드] <T>: 등록 행(NewMessage)·수정 행(ChangedMessage) 어느 목록이든 받는다 */
	private static <T> List<T> requireRows(List<T> rows) {
		if (rows == null || rows.isEmpty()) {
			throw ApiException.badRequest("저장할 메시지를 1건 이상 입력하세요.");
		}
		return rows;
	}

	/** 행마다 필수값·형식 검증. 메시지에 행 번호(1부터)를 넣어 그리드에서 찾을 수 있게 한다 */
	private void validate(List<MessageRecord> records) {
		Set<String> languages = codeMapper.findCodes(LANGUAGE_GROUP, null).stream()
				.map(CodeItem::code)
				.collect(Collectors.toSet());
		for (int i = 0; i < records.size(); i++) {
			MessageRecord r = records.get(i);
			String row = rowLabel(i);
			requireText(r.messageCode(), row + "메시지 코드");
			requireText(r.messageLang(), row + "메시지 언어");
			requireText(r.messageContent(), row + "메시지 내용");
			requireText(r.useYn(), row + "사용여부");
			if (!MESSAGE_CODE_PATTERN.matcher(r.messageCode()).matches()) {
				throw ApiException.badRequest(row + "메시지 코드는 영문 대문자 3자리와 숫자 4자리로 입력하세요. (예: COM0001)");
			}
			if (!languages.contains(r.messageLang())) {
				throw ApiException.badRequest(row + "메시지 언어가 올바르지 않습니다.");
			}
			if (r.messageContent().length() > MESSAGE_CONTENT_MAX) {
				throw ApiException.badRequest(row + "메시지 내용은 " + MESSAGE_CONTENT_MAX + "자 이내로 입력하세요.");
			}
			if (!"Y".equals(r.useYn()) && !"N".equals(r.useYn())) {
				throw ApiException.badRequest(row + "사용여부는 Y 또는 N으로 입력하세요.");
			}
		}
	}

	/**
	 * 코드 + 언어 중복 검사: 요청 안의 행끼리, 그리고 DB의 다른 메시지와.
	 * 메시지 끝에 어떤 값이 겹쳤는지 적는다 (그리드 행 순서가 화면과 달라도 찾을 수 있게).
	 */
	private void requireNoDuplicate(List<MessageRecord> records, List<Long> excludeIds) {
		Set<String> keys = new HashSet<>();
		for (MessageRecord r : records) {
			boolean duplicated = !keys.add(r.codeLangKey())
					|| messageMapper.hasMessage(r.messageCode(), r.messageLang(), excludeIds);
			if (duplicated) {
				throw ApiException.conflict(DUPLICATE_MESSAGE + " (" + r.messageCode() + " / " + r.messageLang() + ")");
			}
		}
	}

	/** 요청 행 → 저장 값 (앞뒤 공백 제거). 검증 전이라 null일 수 있다 */
	private static MessageRecord toRecord(Long messageId, String code, String lang, String content, String useYn,
			LoginUser user) {
		return new MessageRecord(messageId, trim(code), trim(lang), trim(content), trim(useYn), user.userId());
	}

	private static String rowLabel(int index) {
		return (index + 1) + "행의 ";
	}

	private static void requireText(String value, String label) {
		if (isBlank(value)) {
			throw ApiException.badRequest(label + "은(는) 필수입니다.");
		}
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static String trim(String value) {
		return value == null ? null : value.trim();
	}
}
