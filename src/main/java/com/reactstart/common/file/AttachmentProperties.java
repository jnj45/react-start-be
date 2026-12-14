package com.reactstart.common.file;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * application.yml 의 app.attachment.* 설정값 (@ConfigurationProperties 설명은 common/security/JwtProperties 참고)
 *
 * [DataSize] "20MB", "512KB" 같은 문자열을 용량 값으로 바꿔 받는다 (toBytes()로 byte 수). 단위가 없으면 byte.
 * [List] "exe, bat, sh" 처럼 쉼표로 나열한 값은 List로 받는다.
 *
 * @param storage           저장소 종류 (local). FileStorage 구현을 고르는 값 → LocalFileStorage 의 @ConditionalOnProperty
 * @param baseDir           파일 저장 base 디렉토리 (로컬 저장소)
 * @param maxFileSize       파일 1개 최대 용량
 * @param maxTotalSize      첨부파일 ID 하나의 전체 최대 용량 (사용 중인 기존 파일 + 이번 업로드)
 * @param blockedExtensions 업로드를 막는 확장자 (소문자, 점 없이)
 */
@ConfigurationProperties("app.attachment")
public record AttachmentProperties(
		String storage,
		String baseDir,
		DataSize maxFileSize,
		DataSize maxTotalSize,
		List<String> blockedExtensions) {
}
