package com.reactstart.common.file;

import java.io.IOException;
import java.io.OutputStream;

/**
 * 다운로드할 내용 (AttachmentService → AttachmentController). 컨트롤러가 응답 헤더를 쓰고 writer로 본문을 흘려보낸다.
 * 파일 전체를 메모리에 올리지 않고 저장소에서 읽는 대로 응답에 쓰므로 큰 파일·압축도 메모리를 적게 쓴다.
 *
 * @param fileName      다운로드 파일명 (원 파일명, 압축이면 첨부파일.zip)
 * @param contentLength 본문 크기 byte. 압축처럼 미리 알 수 없으면 -1
 * @param writer        본문을 쓰는 함수
 */
public record AttachmentDownload(String fileName, long contentLength, ContentWriter writer) {

	/**
	 * [함수형 인터페이스] 메서드가 하나뿐인 인터페이스 → 람다식 out -> { ... } 으로 구현을 넘길 수 있다.
	 *   Java 기본 Consumer<OutputStream>은 IOException(체크 예외)을 던질 수 없어서 직접 정의한다.
	 */
	@FunctionalInterface
	public interface ContentWriter {
		void writeTo(OutputStream out) throws IOException;
	}
}
