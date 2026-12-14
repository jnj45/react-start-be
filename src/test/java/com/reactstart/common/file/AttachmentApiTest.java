package com.reactstart.common.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import com.jayway.jsonpath.JsonPath;
import com.reactstart.ApiTestSupport;
import com.reactstart.common.config.WebConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/**
 * 첨부파일 API 테스트.
 *
 * [@TestPropertySource] 이 테스트 클래스에서만 설정값을 바꾼다.
 *   - 저장 디렉토리: 실제 ~/attachment 대신 임시 디렉토리
 *   - 용량 한도: 큰 파일을 만들지 않고 검사할 수 있게 작게 (파일 1개 1KB, 전체 3KB)
 *   설정이 다르면 Spring이 애플리케이션을 따로 한 번 더 띄운다 (다른 *ApiTest와 공유하지 않음).
 * 테스트가 끝나면 DB가 롤백되고, 업로드한 파일도 롤백 콜백(AttachmentService.deleteFilesOnRollback)으로 지워진다.
 * MockMultipartFile: 테스트용 업로드 파일 (항목 이름, 원 파일명, 형식, 내용)
 */
@TestPropertySource(properties = {
		"app.attachment.base-dir=${java.io.tmpdir}/react-start-test-attachment",
		"app.attachment.max-file-size=1KB",
		"app.attachment.max-total-size=3KB"})
class AttachmentApiTest extends ApiTestSupport {

	@Autowired
	private AttachmentMapper attachmentMapper;

	@Autowired
	private AttachmentProperties properties;

	private String token;

	@BeforeEach
	void login() throws Exception {
		token = bearer("user1");
	}

	@Test
	void 신규_업로드와_추가_업로드의_순번과_저장_파일명() throws Exception {
		String attachId = upload(null, file("견적서.PDF", "pdf"), file("메모.txt", "hello"));
		assertThat(attachId).matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

		List<AttachmentRecord> records = attachmentMapper.findAttachmentRecords(attachId);
		String yyyymm = YearMonth.now(WebConfig.BUSINESS_ZONE).format(DateTimeFormatter.ofPattern("yyyyMM"));
		assertThat(records).extracting(AttachmentRecord::svrFileName)
				.containsExactly(attachId + "01.pdf", attachId + "02.txt"); // 확장자는 소문자로
		assertThat(records).allSatisfy(r -> {
			assertThat(r.svrFilePath()).isEqualTo(yyyymm);
			assertThat(r.useYn()).isEqualTo("Y");
		});
		assertThat(Files.readString(storedPath(records.get(1)))).isEqualTo("hello");

		// 같은 ID에 추가 → 순번 3, 응답은 전체 목록
		mockMvc.perform(uploadRequest(attachId, file("추가.txt", "more")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attachId").value(attachId))
				.andExpect(jsonPath("$.attachments", hasSize(3)))
				.andExpect(jsonPath("$.attachments[2].attachSeq").value(3))
				.andExpect(jsonPath("$.attachments[2].orgFileName").value("추가.txt"))
				.andExpect(jsonPath("$.attachments[2].fileSize").value(4));

		mockMvc.perform(get("/attachments/" + attachId).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)))
				.andExpect(jsonPath("$[0].orgFileName").value("견적서.PDF"));
	}

	@Test
	void 삭제는_사용여부만_변경하고_삭제한_순번은_재사용_안함() throws Exception {
		String attachId = upload(null, file("a.txt", "a"), file("b.txt", "b"));

		mockMvc.perform(delete("/attachments/" + attachId).header(HttpHeaders.AUTHORIZATION, token).param("attachSeqs", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].attachSeq").value(2));
		AttachmentRecord deleted = attachmentMapper.findAttachmentRecords(attachId).getFirst();
		assertThat(deleted.useYn()).isEqualTo("N");
		assertThat(Files.exists(storedPath(deleted))).isTrue(); // 실제 파일은 남는다

		mockMvc.perform(delete("/attachments/" + attachId).header(HttpHeaders.AUTHORIZATION, token).param("attachSeqs", "1"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("삭제할 첨부파일을 찾을 수 없습니다. (순번 1)"));
		mockMvc.perform(delete("/attachments/" + attachId).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("삭제할 첨부파일을 선택하세요."));

		mockMvc.perform(uploadRequest(attachId, file("c.txt", "c")))
				.andExpect(jsonPath("$.attachments[1].attachSeq").value(3));
	}

	@Test
	void 파일_용량_전체_용량_차단_확장자_검사() throws Exception {
		mockMvc.perform(uploadRequest(null, new MockMultipartFile("files", "big.txt", "text/plain", new byte[1025])))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("'big.txt' 파일이 최대 용량(1KB)을 초과했습니다."));
		mockMvc.perform(uploadRequest(null, file("run.EXE", "x")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("'run.EXE' : exe 파일은 올릴 수 없습니다."));
		mockMvc.perform(uploadRequest(null, new MockMultipartFile("files", "empty.txt", "text/plain", new byte[0])))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("'empty.txt' 은(는) 빈 파일이라 올릴 수 없습니다."));
		mockMvc.perform(uploadRequest(null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("업로드할 파일을 선택하세요."));

		// 전체 용량: 기존(사용 중) 3,000 byte + 추가 100 byte > 3KB(3,072 byte)
		String attachId = upload(null, sized("1.bin", 1000), sized("2.bin", 1000), sized("3.bin", 1000));
		mockMvc.perform(uploadRequest(attachId, sized("4.bin", 100)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("첨부파일 전체 용량이 최대 용량(3KB)을 초과했습니다. (기존 2.9KB, 추가 100B)"));
		// 삭제한 파일은 전체 용량에서 빠진다
		mockMvc.perform(delete("/attachments/" + attachId).header(HttpHeaders.AUTHORIZATION, token).param("attachSeqs", "1"))
				.andExpect(status().isOk());
		mockMvc.perform(uploadRequest(attachId, sized("4.bin", 100)))
				.andExpect(status().isOk());
	}

	@Test
	void 없는_첨부파일_ID와_형식이_틀린_ID() throws Exception {
		mockMvc.perform(uploadRequest("11111111-1111-4111-8111-111111111111", file("a.txt", "a")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("첨부파일을 찾을 수 없습니다."));
		mockMvc.perform(get("/attachments/not-a-uuid").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("첨부파일 ID 형식이 올바르지 않습니다."));
		mockMvc.perform(get("/attachments/11111111-1111-4111-8111-111111111111").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void 단일_파일은_원_파일명으로_전체는_zip으로_다운로드() throws Exception {
		String attachId = upload(null, file("보고서.txt", "first"), file("보고서.txt", "second"), file("c.txt", "third"));

		MvcResult single = mockMvc.perform(get("/attachments/" + attachId + "/download").param("attachSeq", "1")
						.header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/octet-stream"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("filename*=UTF-8''")))
				.andReturn();
		assertThat(fileName(single)).isEqualTo("보고서.txt");
		assertThat(single.getResponse().getContentAsString(StandardCharsets.UTF_8)).isEqualTo("first");

		MvcResult zip = mockMvc.perform(get("/attachments/" + attachId + "/download").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andReturn();
		assertThat(fileName(zip)).isEqualTo(AttachmentService.ZIP_FILE_NAME);
		// 같은 이름은 "이름 (2).확장자"로
		assertThat(unzip(zip.getResponse().getContentAsByteArray()))
				.containsExactly(Map.entry("보고서.txt", "first"), Map.entry("보고서 (2).txt", "second"), Map.entry("c.txt", "third"));

		// 삭제한 파일은 내려받을 수 없다
		mockMvc.perform(delete("/attachments/" + attachId).header(HttpHeaders.AUTHORIZATION, token).param("attachSeqs", "1"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/attachments/" + attachId + "/download").param("attachSeq", "1").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("첨부파일을 찾을 수 없습니다."));
	}

	@Test
	void 저장소에_실제_파일이_없으면_404() throws Exception {
		// 샘플데이터 첨부파일은 DB 행만 있고 파일은 없다
		mockMvc.perform(get("/attachments/00000000-0000-4000-8000-000000000003/download").param("attachSeq", "1")
						.header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("'경비용역_과업지시서.pdf' 파일을 찾을 수 없습니다. 관리자에게 문의하세요."));
	}

	@Test
	void 토큰_없는_업로드_차단() throws Exception {
		mockMvc.perform(multipart("/attachments").file(file("a.txt", "a")))
				.andExpect(status().isUnauthorized());
	}

	// ---------------------------------------------------------------------

	private MockMultipartHttpServletRequestBuilder uploadRequest(String attachId, MockMultipartFile... files) {
		MockMultipartHttpServletRequestBuilder request = multipart("/attachments");
		for (MockMultipartFile f : files) {
			request.file(f);
		}
		if (attachId != null) {
			request.param("attachId", attachId);
		}
		request.header(HttpHeaders.AUTHORIZATION, token);
		return request;
	}

	/** 업로드하고 첨부파일 ID를 돌려준다 */
	private String upload(String attachId, MockMultipartFile... files) throws Exception {
		String body = mockMvc.perform(uploadRequest(attachId, files))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attachments", hasSize(files.length)))
				.andExpect(jsonPath("$.attachId", matchesPattern("[0-9a-f-]{36}")))
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.attachId");
	}

	private static MockMultipartFile file(String name, String content) {
		return new MockMultipartFile("files", name, "text/plain", content.getBytes(StandardCharsets.UTF_8));
	}

	private static MockMultipartFile sized(String name, int bytes) {
		return new MockMultipartFile("files", name, "application/octet-stream", new byte[bytes]);
	}

	private Path storedPath(AttachmentRecord record) {
		return Path.of(properties.baseDir()).resolve(record.svrFilePath()).resolve(record.svrFileName());
	}

	/** Content-Disposition 헤더의 파일명 (filename*=UTF-8''… 을 풀어서) */
	private static String fileName(MvcResult result) {
		return ContentDisposition.parse(result.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION)).getFilename();
	}

	/** zip 내용 → 항목 이름: 내용 (순서 유지) */
	private static Map<String, String> unzip(byte[] bytes) throws Exception {
		Map<String, String> entries = new LinkedHashMap<>();
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				entries.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
			}
		}
		return entries;
	}
}
