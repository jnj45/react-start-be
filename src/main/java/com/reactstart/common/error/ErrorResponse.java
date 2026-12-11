package com.reactstart.common.error;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 모든 오류 응답의 본문 형식: { "message": "..." } (프론트 CLAUDE.md "오류 응답 형식")
 * API 문서에서는 모든 4xx·5xx 응답이 이 형식으로 표시된다 (common/config/OpenApiConfig).
 *
 * [record] 값만 담는 불변 클래스를 한 줄로 선언하는 Java 문법.
 *   생성자, 읽기 메서드 message(), equals/hashCode/toString 을 자동으로 만들어 준다.
 *   JSON 변환(Jackson)도 필드 이름 그대로 된다. 이 프로젝트의 요청·응답·조회결과 타입은 모두 record로 만든다.
 */
@Schema(description = "오류 응답")
public record ErrorResponse(
		@Schema(description = "화면에 그대로 보여 줄 오류 메시지", example = "구매요청을 찾을 수 없습니다.",
				requiredMode = Schema.RequiredMode.REQUIRED) String message) {
}
