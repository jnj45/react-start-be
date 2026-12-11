package com.reactstart.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * POST /auth/login 요청 본문 (프론트 LoginRequest)
 *
 * [Bean Validation] 필드에 @NotBlank 같은 제약을 붙이고 컨트롤러에서 @Valid 로 검사한다.
 *   어기면 컨트롤러 메서드가 실행되지 않고 400 { message: "아이디를 입력하세요." } (GlobalExceptionHandler).
 *   이렇게 "형식" 검증은 요청 record에, 업무 규칙(날짜 비교, 상태 확인 등)은 서비스에 둔다.
 *
 * [@Schema] API 문서(Swagger UI)에 보이는 필드 설명·예시값. 코드 동작에는 영향이 없다 (설정은 common/config/OpenApiConfig).
 *   - description: 필드 설명, example: 예시값 (Try it out 기본값으로도 쓰인다)
 *   - requiredMode = REQUIRED: 필수 표시. @NotBlank·@NotNull이 붙은 필드는 적지 않아도 자동으로 필수가 된다.
 *     서비스에서 검증하는 필수값(PurchaseRequestSaveRequest)은 직접 적는다.
 *   - allowableValues: 정해진 값 목록 (LoginResponse.status). 공통코드처럼 DB에서 바뀌는 값에는 쓰지 않는다.
 *   record 컴포넌트에 붙이면 필드·읽기 메서드·생성자 파라미터에 함께 적용된다.
 *
 * @param trustedDeviceToken 이 브라우저가 "30일간 OTP 생략"으로 등록돼 있으면 그 토큰 (없으면 null)
 */
public record LoginRequest(
		@Schema(description = "아이디", example = "user1")
		@NotBlank(message = "아이디를 입력하세요.") String userId,
		@Schema(description = "비밀번호", example = "1111")
		@NotBlank(message = "비밀번호를 입력하세요.") String password,
		@Schema(description = "신뢰 기기 토큰. 이전 OTP 인증 때 \"30일간 OTP 생략\"으로 받은 값이 있으면 보낸다")
		String trustedDeviceToken) {
}
