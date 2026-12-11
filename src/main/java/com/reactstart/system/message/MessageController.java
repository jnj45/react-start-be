package com.reactstart.system.message;

import java.util.List;
import java.util.Map;
import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 메시지관리 API (프론트 features/system/message). 컨트롤러·API 문서 어노테이션 작성법은 auth/AuthController.java 상단 참고.
 *   GET  /messages?messageCode=&messageContent=   목록 (관리자)
 *   POST /messages                                그리드 저장: 신규 행 등록 + 수정 행 수정 → { createdCount, updatedCount } (관리자)
 *   POST /messages/cache/refresh                  메시지 캐시 즉시 갱신 → 204 (관리자)
 *   GET  /messages/bundle?lang=ko                 화면용 메시지 묶음 { 코드: 내용 } (로그인 사용자 누구나)
 */
@Tag(name = "메시지관리", description = "다국어 메시지 조회·등록·수정과 메시지 캐시. 번들 조회 외에는 시스템 관리자만")
@RestController
@RequestMapping("/messages")
public class MessageController {

	private final MessageService messageService;

	public MessageController(MessageService messageService) {
		this.messageService = messageService;
	}

	@Operation(summary = "메시지 목록", description = "메시지 코드·내용은 부분 일치(대소문자 무시), 빈 값이면 전체. 메시지 코드 → 언어 순")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "403", description = "시스템 관리자가 아님")
	@GetMapping
	public List<Message> search(@CurrentUser LoginUser user, MessageSearch search) {
		return messageService.search(user, search);
	}

	/**
	 * 등록·수정을 한 API로 받는다: 그리드는 신규 행과 수정 행을 함께 보내므로 서비스에서 messageId로 나눠 처리한다.
	 * 등록만 있어도 새 리소스 하나를 만드는 것이 아니라 "목록 저장"이라 201이 아닌 200으로 응답한다.
	 */
	@Operation(summary = "메시지 저장 (신규·수정 행)", description = """
			그리드의 신규 행과 수정 행을 한 번에 저장합니다. 행마다 `messageId`가 **없으면 등록**, **있으면 수정**합니다.
			수정 행은 메시지 코드·언어도 바꿀 수 있습니다. 한 행이라도 실패하면 아무것도 저장하지 않습니다.
			저장이 끝나면 메시지 캐시를 갱신합니다.
			""")
	@ApiResponse(responseCode = "200", description = "성공 (등록·수정 건수)")
	@ApiResponse(responseCode = "400", description = "필수값·형식 검증 실패 (사유와 행 번호는 message)")
	@ApiResponse(responseCode = "403", description = "시스템 관리자가 아님")
	@ApiResponse(responseCode = "404", description = "수정 행의 메시지 ID가 없음")
	@ApiResponse(responseCode = "409", description = "메시지 코드와 언어가 중복됨 (요청 안 또는 기존 메시지와)")
	@PostMapping
	public MessageSaveResponse save(@CurrentUser LoginUser user, @RequestBody MessageSaveRequest request) {
		return messageService.save(user, request);
	}

	/** @ResponseStatus(NO_CONTENT): 돌려줄 본문이 없으면 204 (메서드 반환형 void) */
	@Operation(summary = "메시지 캐시 갱신", description = "DB의 메시지를 지금 다시 읽어 서버 캐시를 바꿉니다. 저장 API(POST /messages)는 자동으로 갱신하므로 DB를 직접 고친 경우에 씁니다.")
	@ApiResponse(responseCode = "204", description = "갱신됨")
	@ApiResponse(responseCode = "403", description = "시스템 관리자가 아님")
	@PostMapping("/cache/refresh")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void refreshCache(@CurrentUser LoginUser user) {
		messageService.refreshCache(user);
	}

	@Operation(summary = "화면용 메시지 묶음", description = """
			사용 중(`useYn = Y`)인 메시지를 `{ "메시지 코드": "내용" }` 형태로 돌려줍니다 (서버 캐시에서 응답).
			`{0}`, `{1}` 자리 표시는 화면에서 값으로 바꿉니다. 없는 언어면 빈 객체 `{}`.
			""")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "400", description = "언어 누락")
	@GetMapping("/bundle")
	public Map<String, String> findMessageBundle(
			// 필수값이지만 빠졌을 때 "언어를 입력하세요."로 답하려고 서비스에서 검사한다 → 문서의 필수 표시는 @Parameter(required)
			@Parameter(description = "언어 (공통코드 LANGUAGE)", example = "ko", required = true)
			@RequestParam(required = false) String lang) {
		return messageService.findMessageBundle(lang);
	}
}
