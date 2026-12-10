package com.reactstart.common.security;

import java.io.IOException;
import com.reactstart.common.error.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * 보안 필터 단계의 401·403 응답을 { message } JSON으로 만든다.
 * (보안 필터는 컨트롤러보다 앞에서 실행되므로 GlobalExceptionHandler가 처리하지 못한다)
 *
 * - 401: 토큰 없음·만료·위조 → 프론트는 401을 받으면 로그인 화면으로 이동한다 (shared/api/client.ts)
 * - 403: 로그인은 했지만 권한(ROLE) 부족
 */
@Component
public class JsonSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final JsonMapper jsonMapper;

	public JsonSecurityErrorHandler(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
			throws IOException {
		write(response, HttpStatus.UNAUTHORIZED, "인증이 만료되었습니다.");
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
			throws IOException {
		write(response, HttpStatus.FORBIDDEN, "권한이 없습니다.");
	}

	private void write(HttpServletResponse response, HttpStatus status, String message) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		jsonMapper.writeValue(response.getOutputStream(), new ErrorResponse(message));
	}
}
