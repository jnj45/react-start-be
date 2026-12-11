package com.reactstart.auth;

import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
 *
 * [API 문서 어노테이션] 코드 동작에는 영향이 없고 Swagger UI(/api/swagger-ui.html)에만 쓰인다. 설정은 common/config/OpenApiConfig.java
 * - @Tag(name, description): Swagger UI에서 이 컨트롤러의 API를 묶는 그룹
 * - @Operation(summary, description): API 한 줄 제목과 자세한 설명(Markdown 가능)
 * - @ApiResponse(responseCode, description): 정상 외 주요 응답. 4xx 응답 본문은 자동으로 { message } 형식으로 표시되고,
 *     토큰이 필요한 API의 401은 따로 적지 않아도 자동으로 붙는다 (OpenApiConfig)
 *   주의: @ApiResponse를 하나라도 쓰면 springdoc이 기본 200 응답을 만들지 않는다 → 성공 응답(200 또는 204)도 함께 적는다
 *   (@ResponseStatus(CREATED)가 붙은 메서드는 201이 자동으로 들어간다. 빠뜨리면 OpenApiDocsTest가 실패한다)
 * - @SecurityRequirements: 값 없이 붙이면 "토큰 없이 호출하는 API"로 표시 (SecurityConfig에서 permitAll 한 API만)
 * - 요청·응답 record의 필드 설명은 record에 @Schema 로 쓴다 (LoginRequest 참고)
 */
@Tag(name = "인증", description = "로그인(아이디·비밀번호 → 필요하면 OTP 2단계), 내 정보, 로그아웃")
@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@Operation(summary = "로그인 1단계: 아이디·비밀번호", description = """
			응답 `status`에 따라 다음 단계가 달라집니다.
			- `OK`: 로그인 완료 → `accessToken`, `user` (신뢰 기기 토큰이 유효하면 OTP를 생략하고 바로 OK)
			- `OTP_REQUIRED`: `otpToken`으로 **POST /auth/otp/verify** 호출
			- `OTP_SETUP_REQUIRED`: `setup.otpauthUrl`을 QR 코드로 보여 OTP 앱에 등록한 뒤 **POST /auth/otp/verify** 호출
			""")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "400", description = "아이디·비밀번호 미입력")
	@ApiResponse(responseCode = "401", description = "아이디 또는 비밀번호가 올바르지 않음")
	@SecurityRequirements
	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@Operation(summary = "로그인 2단계: OTP 인증번호", description = """
			성공하면 `status: OK`와 `accessToken`을 받습니다.
			`rememberDevice: true`로 보내면 `trustedDeviceToken`도 받으므로, 브라우저에 보관했다가 다음 로그인 요청에 보냅니다.
			""")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "400", description = "인증번호 미입력·6자리 숫자 아님")
	@ApiResponse(responseCode = "401", description = "인증번호 불일치(남은 횟수 안내) 또는 인증 시간 만료")
	@SecurityRequirements
	@PostMapping("/otp/verify")
	public LoginResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
		return authService.verifyOtp(request);
	}

	@Operation(summary = "내 정보", description = "현재 토큰의 사용자 정보. 화면을 새로고침했을 때 로그인 상태를 되살리는 데 쓴다.")
	@GetMapping("/me")
	public AuthUser findMe(@CurrentUser LoginUser user) {
		return authService.findMe(user.userId());
	}

	/**
	 * JWT는 서버에 저장하지 않으므로 서버에서 할 일이 없다. 프론트가 보관한 토큰을 지우면 로그아웃 완료.
	 * (토큰 즉시 무효화가 필요해지면 차단 목록 테이블을 두고 보안 필터에서 확인하는 방식으로 확장)
	 * ResponseEntity.noContent(): 204 No Content (성공, 본문 없음)
	 */
	@Operation(summary = "로그아웃", description = "서버에서 할 일은 없습니다. 프론트가 보관한 토큰을 지우면 로그아웃이 끝납니다.")
	@ApiResponse(responseCode = "204", description = "성공 (본문 없음)")
	@SecurityRequirements
	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent().build();
	}
}
