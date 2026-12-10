package com.reactstart.common.error;

import org.springframework.http.HttpStatus;

/**
 * 업무 오류 예외. 서비스에서 throw 하면 GlobalExceptionHandler가 { "message": ... } 응답으로 바꾼다.
 *
 * 사용 예) throw ApiException.notFound("구매요청을 찾을 수 없습니다.");
 * 메시지는 화면에 그대로 보이므로 사용자가 이해할 수 있는 한국어 문장으로 쓴다 (프론트 getErrorMessage).
 *
 * RuntimeException(언체크 예외)을 상속 → 메서드 선언에 throws 를 적지 않아도 되고,
 * @Transactional 메서드에서 던지면 기본적으로 DB 작업이 롤백된다.
 */
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	public ApiException(HttpStatus status, String message) {
		super(message);
		this.status = status;
	}

	public HttpStatus getStatus() {
		return status;
	}

	/** 400 입력값 오류 */
	public static ApiException badRequest(String message) {
		return new ApiException(HttpStatus.BAD_REQUEST, message);
	}

	/** 401 인증 실패 (로그인·OTP 실패, 토큰 만료) */
	public static ApiException unauthorized(String message) {
		return new ApiException(HttpStatus.UNAUTHORIZED, message);
	}

	/** 403 권한 없음 (예: 다른 사람의 문서 수정) */
	public static ApiException forbidden(String message) {
		return new ApiException(HttpStatus.FORBIDDEN, message);
	}

	/** 404 대상 없음 */
	public static ApiException notFound(String message) {
		return new ApiException(HttpStatus.NOT_FOUND, message);
	}

	/** 409 현재 상태에서 할 수 없는 작업 (예: 작성중이 아닌 문서 수정) */
	public static ApiException conflict(String message) {
		return new ApiException(HttpStatus.CONFLICT, message);
	}

	/** 410 더 이상 유효하지 않은 절차 (예: OTP 인증 시간 만료 → 처음부터 다시 로그인) */
	public static ApiException gone(String message) {
		return new ApiException(HttpStatus.GONE, message);
	}
}
