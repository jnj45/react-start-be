package com.reactstart.common.file;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 서버 디스크에 저장하는 첨부파일 저장소: <base 디렉토리>/<filePath>/<fileName>
 *
 * [@ConditionalOnProperty] 설정값이 조건에 맞을 때만 이 Bean을 등록한다.
 *   app.attachment.storage = local 이거나 값이 없으면(matchIfMissing) 등록.
 *   클라우드 저장소를 추가하면 그 클래스에는 havingValue = "s3" 처럼 다른 값을 주어 둘 중 하나만 등록되게 한다.
 *
 * [java.nio.file] Path = 파일 경로, Files = 파일 읽기·쓰기 도우미 (java.io.File 보다 최신 API)
 */
@Component
@ConditionalOnProperty(name = "app.attachment.storage", havingValue = "local", matchIfMissing = true)
public class LocalFileStorage implements FileStorage {

	private final Path baseDir;

	public LocalFileStorage(AttachmentProperties properties) {
		// toAbsolutePath + normalize: "~/attachment/../x" 같은 경로를 실제 절대 경로로 정리
		this.baseDir = Path.of(properties.baseDir()).toAbsolutePath().normalize();
	}

	@Override
	public void save(String filePath, String fileName, InputStream content) {
		Path target = resolve(filePath, fileName);
		try {
			// 년월 디렉토리가 없으면 만든다 (상위 디렉토리까지 한 번에, 이미 있으면 그대로)
			Files.createDirectories(target.getParent());
			Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			throw new UncheckedIOException("첨부파일 저장 실패: " + target, e);
		}
	}

	@Override
	public boolean exists(String filePath, String fileName) {
		return Files.isRegularFile(resolve(filePath, fileName));
	}

	@Override
	public InputStream open(String filePath, String fileName) {
		Path target = resolve(filePath, fileName);
		try {
			return Files.newInputStream(target);
		} catch (IOException e) {
			throw new UncheckedIOException("첨부파일 읽기 실패: " + target, e);
		}
	}

	@Override
	public void delete(String filePath, String fileName) {
		Path target = resolve(filePath, fileName);
		try {
			Files.deleteIfExists(target);
		} catch (IOException e) {
			throw new UncheckedIOException("첨부파일 삭제 실패: " + target, e);
		}
	}

	/**
	 * base 디렉토리 아래의 실제 경로. 값은 서버가 만든 것이지만 혹시 "../" 가 섞여 base 밖을 가리키면 막는다 (경로 조작 방지)
	 */
	private Path resolve(String filePath, String fileName) {
		Path target = baseDir.resolve(filePath).resolve(fileName).normalize();
		if (!target.startsWith(baseDir)) {
			throw new IllegalArgumentException("첨부파일 경로가 저장소 밖을 가리킵니다: " + filePath + "/" + fileName);
		}
		return target;
	}
}
