package com.reactstart.auth;

import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 API (프론트 features/auth/api.ts)
 *   POST /auth/login       아이디·비밀번호 → OK / OTP_REQUIRED / OTP_SETUP_REQUIRED
 *   POST /auth/otp/verify  OTP 6자리 → OK
 *   GET  /auth/me          현재 로그인 사용자
 *   POST /auth/logout      204
 *
 * [Spring MVC 컨트롤러]
 * - @RestController: 메서드 반환값을 JSON으로 바꿔 응답 본문에 쓴다 (record → JSON 자동 변환, Jackson).
 * - @RequestMapping("/auth"): 이 클래스 모든 API 경로의 앞부분. 실제 URL은 context-path가 붙어 /api/auth/...
 * - @GetMapping / @PostMapping / @PutMapping / @DeleteMapping: HTTP 메서드 + 경로
 * - @RequestBody: 요청 본문 JSON → record. @Valid 를 함께 쓰면 record의 검증 어노테이션(@NotBlank 등)을 검사
 * - @PathVariable: 경로의 {이름} 값 (MenuController), 쿼리스트링은 record 파라미터로 바로 받는다 (PurchaseRequestController)
 * - 컨트롤러는 요청을 받아 서비스에 넘기고 결과를 돌려주는 일만 한다. 업무 규칙·DB 작업은 서비스에.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@PostMapping("/otp/verify")
	public LoginResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
		return authService.verifyOtp(request);
	}

	@GetMapping("/me")
	public AuthUser me(@CurrentUser LoginUser user) {
		return authService.me(user.userId());
	}

	/**
	 * JWT는 서버에 저장하지 않으므로 서버에서 할 일이 없다. 프론트가 보관한 토큰을 지우면 로그아웃 완료.
	 * (토큰 즉시 무효화가 필요해지면 차단 목록 테이블을 두고 보안 필터에서 확인하는 방식으로 확장)
	 * ResponseEntity.noContent(): 204 No Content (성공, 본문 없음)
	 */
	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent().build();
	}
}
