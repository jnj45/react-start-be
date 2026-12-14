package com.reactstart.common.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 컨트롤러에서 발생한 예외를 한 곳에서 { message } 응답으로 바꾼다.
 *
 * [Spring MVC]
 * - @RestControllerAdvice: 모든 @RestController에 공통으로 적용되는 예외 처리기.
 * - @ExceptionHandler(예외클래스): 그 예외(와 하위 예외)가 컨트롤러 밖으로 나오면 이 메서드가 응답을 만든다.
 * - ResponseEntity: 상태코드 + 헤더 + 본문을 직접 지정하는 응답 객체.
 * → 컨트롤러·서비스에서는 try-catch로 응답을 만들지 말고 ApiException을 던지기만 한다.
 *
 * 인증(401)·권한(403) 오류 중 컨트롤러에 도달하기 전에 걸러지는 것은 JsonSecurityErrorHandler가 처리한다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** 업무 오류: 서비스에서 지정한 상태코드·메시지 그대로 */
	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ErrorResponse> handleApi(ApiException e) {
		return ResponseEntity.status(e.getStatus()).body(new ErrorResponse(e.getMessage()));
	}

	/** @Valid 검증 실패 (요청 본문 record의 @NotBlank 등): 첫 번째 오류 메시지 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
		String message = e.getBindingResult().getAllErrors().stream()
				.findFirst()
				.map(error -> error.getDefaultMessage())
				.orElse("입력값이 올바르지 않습니다.");
		return badRequest(message);
	}

	/** JSON 형식 오류, 타입 불일치 (숫자 칸에 문자 등) */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
		return badRequest("요청 형식이 올바르지 않습니다.");
	}

	@ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
	public ResponseEntity<ErrorResponse> handleBadParameter(Exception e) {
		return badRequest("요청 값이 올바르지 않습니다.");
	}

	/**
	 * 업로드 요청 전체가 spring.servlet.multipart.max-request-size 를 넘음 (파일 1개·첨부 전체 용량 검사는 AttachmentService)
	 * [MaxUploadSizeExceededException] 컨트롤러에 들어가기 전, multipart 요청을 읽는 단계에서 난다
	 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException e) {
		return badRequest("한 번에 올릴 수 있는 파일 용량을 초과했습니다. 나누어 올려 주세요.");
	}

	/** multipart 형식이 아닌 요청을 업로드 API로 보냄 */
	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<ErrorResponse> handleMultipart(MultipartException e) {
		return badRequest("파일 업로드 요청 형식이 올바르지 않습니다.");
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(NoResourceFoundException e) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("요청한 API를 찾을 수 없습니다."));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethod(HttpRequestMethodNotSupportedException e) {
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(new ErrorResponse("지원하지 않는 요청 방식입니다."));
	}

	/** 그 밖의 예상하지 못한 오류: 내부 정보(SQL, 스택)는 로그에만 남기고 화면에는 일반 문구 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
		log.error("처리되지 않은 오류", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ErrorResponse("서버 처리 중 오류가 발생했습니다. 잠시 후 다시 시도하세요."));
	}

	private static ResponseEntity<ErrorResponse> badRequest(String message) {
		return ResponseEntity.badRequest().body(new ErrorResponse(message));
	}
}
