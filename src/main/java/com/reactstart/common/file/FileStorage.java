package com.reactstart.common.file;

import java.io.InputStream;

/**
 * 첨부파일 저장소. 파일을 "어디에" 두는지는 구현체가 정하고, AttachmentService는 이 인터페이스만 쓴다.
 *
 * [클라우드 전환] 저장 위치는 (filePath, fileName) 두 값으로만 가리킨다 = DB의 svr_file_path, svr_file_name.
 *   - 로컬 디스크(LocalFileStorage): base 디렉토리/filePath/fileName
 *   - 클라우드(예: S3, Azure Blob)  : 버킷 안의 키 "filePath/fileName"
 *   → 클라우드용 구현 클래스를 하나 추가하고 application.yml 의 app.attachment.storage 값만 바꾸면 되고,
 *     서비스·DB·API는 바꾸지 않는다. (구현 선택 방법은 LocalFileStorage 의 @ConditionalOnProperty 참고)
 *
 * [인터페이스 + DI] 서비스는 생성자에서 FileStorage 타입으로 주입받는다. Spring이 이 인터페이스를 구현한 Bean을 찾아 넣어 준다.
 *   구현 Bean이 둘 이상 등록되면 어느 것인지 몰라 시작 시 오류 → 조건(@ConditionalOnProperty)으로 하나만 등록되게 한다.
 *
 * 입출력 오류는 java.io.UncheckedIOException(언체크 예외)으로 던진다 → 전역 예외 처리에서 500
 */
public interface FileStorage {

	/** 파일을 저장한다. 같은 위치에 파일이 있으면 덮어쓴다 */
	void save(String filePath, String fileName, InputStream content);

	boolean exists(String filePath, String fileName);

	/** 파일 내용을 읽는 스트림. 다 읽은 뒤 호출한 쪽에서 닫는다 (try-with-resources) */
	InputStream open(String filePath, String fileName);

	/** 파일을 지운다. 없으면 아무것도 하지 않는다 (업로드 도중 실패했을 때 이미 저장한 파일을 치우는 용도) */
	void delete(String filePath, String fileName);
}
