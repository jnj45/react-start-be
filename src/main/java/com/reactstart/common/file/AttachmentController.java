package com.reactstart.common.file;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일 공통 API. 컨트롤러·API 문서 어노테이션 작성법은 auth/AuthController.java 상단 참고. 업무 규칙은 AttachmentService 상단.
 *   GET    /attachments/{attachId}                              사용 중인 파일 목록
 *   POST   /attachments?attachId=     (multipart: files)        업로드 (attachId 없으면 신규, 있으면 추가) → { attachId, attachments }
 *   DELETE /attachments/{attachId}?attachSeqs=1&attachSeqs=2    삭제 (use_yn = N) → 남은 파일 목록
 *   GET    /attachments/{attachId}/download?attachSeq=1        다운로드 (attachSeq 없으면 전체를 zip으로)
 * 로그인 사용자면 누구나 호출할 수 있다. 업무 문서별 권한(본인 문서만 등)은 그 업무 API에서 확인한다.
 */
@Tag(name = "첨부파일", description = "첨부파일 업로드·삭제·다운로드 (업무 공통)")
@RestController
@RequestMapping("/attachments")
public class AttachmentController {

	private final AttachmentService attachmentService;

	public AttachmentController(AttachmentService attachmentService) {
		this.attachmentService = attachmentService;
	}

	@Operation(summary = "첨부파일 목록", description = "사용 중인 파일만 순번 순. 없는 첨부파일 ID면 빈 배열")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "400", description = "첨부파일 ID 형식 오류")
	@GetMapping("/{attachId}")
	public List<Attachment> findAttachments(
			@Parameter(description = "첨부파일 ID") @PathVariable String attachId) {
		return attachmentService.findAttachments(attachId);
	}

	/**
	 * [multipart/form-data] 파일 업로드 요청 형식. consumes로 이 형식만 받는다고 표시한다 (문서에도 파일 선택 칸으로 나온다).
	 * [@RequestPart] multipart 요청의 한 항목. 같은 이름(files)으로 여러 파일을 보내면 List<MultipartFile>로 받는다.
	 * [MultipartFile] 업로드된 파일 하나: getOriginalFilename()(사용자 파일명), getSize(), getInputStream()
	 * attachId는 @RequestParam → 쿼리스트링(?attachId=)이나 multipart의 텍스트 항목 어느 쪽으로 보내도 받는다.
	 */
	@Operation(summary = "첨부파일 업로드", description = """
			여러 파일을 `files` 항목으로 올립니다. `attachId`가 **없으면 새 첨부파일 ID**를 매기고, **있으면 그 ID에 파일을 추가**합니다.
			응답의 `attachId`를 업무 문서 저장 요청(예: 구매요청 `attachId`)에 담아 보내세요.
			파일 1개 최대 용량, 첨부파일 ID 전체 최대 용량(기존 + 추가), 업로드 금지 확장자는 서버 설정(app.attachment)을 따릅니다.
			""")
	@ApiResponse(responseCode = "200", description = "성공 (첨부파일 ID와 사용 중인 파일 전체 목록)")
	@ApiResponse(responseCode = "400", description = "파일 없음, 용량 초과, 업로드 금지 확장자, 최대 개수 초과 등 (사유는 message)")
	@ApiResponse(responseCode = "404", description = "추가 업로드할 첨부파일 ID가 없음")
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public AttachmentUploadResponse uploadFiles(@CurrentUser LoginUser user,
			@Parameter(description = "추가 업로드할 첨부파일 ID. 신규면 보내지 않는다") @RequestParam(required = false) String attachId,
			@Parameter(description = "업로드할 파일 (여러 개)") @RequestPart(name = "files", required = false) List<MultipartFile> files) {
		return attachmentService.uploadFiles(user, attachId, files);
	}

	@Operation(summary = "첨부파일 삭제", description = """
			`attachSeqs`의 파일들을 삭제합니다 (사용여부만 N으로 바꾸고 실제 파일은 남깁니다). 하나라도 없으면 아무것도 삭제하지 않습니다.
			응답은 삭제 후 남은 파일 목록입니다.
			""")
	@ApiResponse(responseCode = "200", description = "성공 (남은 파일 목록)")
	@ApiResponse(responseCode = "400", description = "첨부파일 ID 형식 오류, 삭제할 순번 없음")
	@ApiResponse(responseCode = "404", description = "없는 첨부파일 ID, 없거나 이미 삭제된 순번")
	@DeleteMapping("/{attachId}")
	public List<Attachment> deleteFiles(@CurrentUser LoginUser user,
			@Parameter(description = "첨부파일 ID") @PathVariable String attachId,
			@Parameter(description = "삭제할 첨부파일 순번 (여러 개는 attachSeqs=1&attachSeqs=2)")
			@RequestParam(required = false) List<Integer> attachSeqs) {
		return attachmentService.deleteFiles(user, attachId, attachSeqs);
	}

	/**
	 * 파일 내용을 HttpServletResponse에 직접 쓴다 (반환형 void). 저장소에서 읽는 대로 흘려보내 큰 파일도 메모리를 적게 쓴다.
	 * [Content-Disposition: attachment] 브라우저가 화면에 열지 않고 파일로 저장하게 하는 헤더.
	 *   ContentDisposition이 한글 파일명을 표준 형식(filename*=UTF-8''...)으로 인코딩해 준다.
	 * 본문 형식은 항상 application/octet-stream (업로드된 HTML 등이 브라우저에서 실행되지 않게).
	 * 문서: 성공 응답이 파일(binary)임을 @ApiResponse content로 적는다 → 프론트 코드 생성 시 Blob으로 받는다.
	 */
	@Operation(summary = "첨부파일 다운로드", description = """
			`attachSeq`가 있으면 그 파일 하나를 원 파일명으로, **없으면 사용 중인 파일 전체를 `첨부파일.zip`으로 압축**해서 내려줍니다.
			파일명은 `Content-Disposition` 헤더(`filename*=UTF-8''…`)에 있습니다.
			""")
	@ApiResponse(responseCode = "200", description = "파일 내용", content = @Content(
			mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE, schema = @Schema(type = "string", format = "binary")))
	@ApiResponse(responseCode = "400", description = "첨부파일 ID 형식 오류")
	@ApiResponse(responseCode = "404", description = "없거나 삭제된 파일, 다운로드할 파일 없음, 저장소에 실제 파일 없음")
	@GetMapping("/{attachId}/download")
	public void downloadFiles(
			@Parameter(description = "첨부파일 ID") @PathVariable String attachId,
			@Parameter(description = "첨부파일 순번. 없으면 전체를 zip으로") @RequestParam(required = false) Integer attachSeq,
			HttpServletResponse response) throws IOException {
		AttachmentDownload download = attachmentService.downloadFiles(attachId, attachSeq);
		response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
		response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
				ContentDisposition.attachment().filename(download.fileName(), StandardCharsets.UTF_8).build().toString());
		if (download.contentLength() >= 0) {
			response.setContentLengthLong(download.contentLength());
		}
		download.writer().writeTo(response.getOutputStream());
	}
}
