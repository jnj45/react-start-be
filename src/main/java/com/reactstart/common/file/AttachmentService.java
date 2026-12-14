package com.reactstart.common.file;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import com.reactstart.common.error.ApiException;
import com.reactstart.common.security.LoginUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일 업로드·삭제·다운로드 공통기능 (명세: docs/spec/첨부파일공통기능-be.md)
 *
 * 첨부파일 ID와 순번
 *   - 첨부파일 ID(UUID) 하나가 업무 문서 하나의 파일 묶음. 업무 테이블은 attach_id 컬럼에 이 값을 저장한다 (예: purchase_request)
 *   - 순번은 ID 안에서 1부터 차례로 (최대 99). 삭제한 파일도 번호를 차지하므로 새 파일은 "지금까지 가장 큰 순번 + 1"
 * 업로드 (uploadFiles)
 *   - attachId가 없으면 새 ID를 매기고, 있으면 그 ID에 파일을 추가한다 (없는 ID면 404)
 *   - 검사: 파일명 255자 이내, 빈 파일 금지, 차단 확장자 금지, 파일 1개 최대 용량, ID 전체 최대 용량(사용 중인 기존 파일 + 이번 파일)
 *   - 저장 파일명: 첨부파일ID + 순번 2자리 + .확장자 (예: 0f8b…9b3001.pdf), 저장 경로: 업로드 년월(YYYYMM)
 *   - 저장 위치는 FileStorage가 정한다 (로컬 디스크 / 클라우드 전환 시 구현만 교체)
 *   - DB 저장이 실패해 롤백되면 이미 저장한 파일도 지운다 (deleteFilesOnRollback)
 * 삭제 (deleteFiles): use_yn = N 으로만 바꾸고 실제 파일은 지우지 않는다
 * 다운로드 (downloadFiles): 순번을 주면 그 파일 하나, 안 주면 사용 중인 파일 전체를 zip으로 압축
 */
@Service
public class AttachmentService {

	private static final Logger log = LoggerFactory.getLogger(AttachmentService.class);

	static final String ZIP_FILE_NAME = "첨부파일.zip";
	private static final int ATTACH_SEQ_MAX = 99;
	private static final int FILE_NAME_MAX = 255;
	private static final int EXTENSION_MAX = 20;
	private static final String USE_Y = "Y";
	private static final String USE_N = "N";
	/** UUID.randomUUID().toString() 형식 (소문자 16진수 8-4-4-4-12). 저장 파일명에 들어가므로 다른 문자는 받지 않는다 */
	private static final Pattern ATTACH_ID_PATTERN =
			Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
	private static final DateTimeFormatter YYYYMM = DateTimeFormatter.ofPattern("yyyyMM");

	private final AttachmentMapper attachmentMapper;
	private final FileStorage fileStorage;
	private final AttachmentProperties properties;
	private final Clock clock;

	public AttachmentService(AttachmentMapper attachmentMapper, FileStorage fileStorage,
			AttachmentProperties properties, Clock clock) {
		this.attachmentMapper = attachmentMapper;
		this.fileStorage = fileStorage;
		this.properties = properties;
		this.clock = clock;
	}

	/** 사용 중인 파일 목록. 없는 ID면 빈 목록 */
	public List<Attachment> findAttachments(String attachId) {
		requireAttachIdFormat(attachId);
		return attachmentMapper.findAttachments(attachId);
	}

	/**
	 * 업무 문서를 저장할 때 화면이 보낸 첨부파일 ID를 확인한다 (형식이 틀리거나 업로드된 적 없는 ID면 400).
	 * 사용 예) PurchaseRequestService.validate
	 */
	public void requireAttachId(String attachId) {
		requireAttachIdFormat(attachId);
		if (!attachmentMapper.hasAttachId(attachId)) {
			throw ApiException.badRequest("첨부파일 정보를 찾을 수 없습니다. 파일을 다시 올려 주세요.");
		}
	}

	@Transactional
	public AttachmentUploadResponse uploadFiles(LoginUser user, String attachId, List<MultipartFile> files) {
		if (files == null || files.isEmpty()) {
			throw ApiException.badRequest("업로드할 파일을 선택하세요.");
		}
		List<UploadFile> uploads = files.stream().map(this::toUploadFile).toList();

		String id;
		List<AttachmentRecord> current;
		if (attachId == null || attachId.isBlank()) {
			id = UUID.randomUUID().toString();
			current = List.of();
		} else {
			id = attachId.trim();
			requireAttachIdFormat(id);
			current = attachmentMapper.findAttachmentRecordsForUpdate(id);
			if (current.isEmpty()) {
				throw ApiException.notFound("첨부파일을 찾을 수 없습니다.");
			}
		}
		validateTotalSize(current, uploads);
		int nextSeq = current.stream().mapToInt(AttachmentRecord::attachSeq).max().orElse(0) + 1;
		if (nextSeq + uploads.size() - 1 > ATTACH_SEQ_MAX) {
			throw ApiException.badRequest("첨부파일은 최대 " + ATTACH_SEQ_MAX + "개까지 올릴 수 있습니다. (삭제한 파일 포함)");
		}

		String filePath = YearMonth.now(clock).format(YYYYMM);
		List<AttachmentRecord> stored = new ArrayList<>();
		deleteFilesOnRollback(stored);
		for (UploadFile upload : uploads) {
			int seq = nextSeq++;
			// %02d: 2자리 숫자, 빈 자리는 0 (1 → "01")
			String svrFileName = id + "%02d".formatted(seq) + (upload.extension().isEmpty() ? "" : "." + upload.extension());
			AttachmentRecord record = new AttachmentRecord(id, seq, upload.orgFileName(), svrFileName, filePath,
					upload.file().getSize(), USE_Y);
			stored.add(record); // 저장 도중 실패해도 쓰다 만 파일을 지울 수 있게 먼저 넣는다
			// [try-with-resources] 괄호 안에서 연 스트림은 블록이 끝나면(예외가 나도) 자동으로 닫힌다
			try (InputStream content = upload.file().getInputStream()) {
				fileStorage.save(filePath, svrFileName, content);
			} catch (IOException e) {
				throw new UncheckedIOException("업로드 파일 읽기 실패: " + upload.orgFileName(), e);
			}
			attachmentMapper.insertAttachment(record, user.userId());
		}
		return new AttachmentUploadResponse(id, attachmentMapper.findAttachments(id));
	}

	/** 삭제 후 남은(사용 중인) 파일 목록을 돌려준다 */
	@Transactional
	public List<Attachment> deleteFiles(LoginUser user, String attachId, List<Integer> attachSeqs) {
		requireAttachIdFormat(attachId);
		List<Integer> seqs = attachSeqs == null ? List.of()
				: attachSeqs.stream().filter(Objects::nonNull).distinct().toList();
		if (seqs.isEmpty()) {
			throw ApiException.badRequest("삭제할 첨부파일을 선택하세요.");
		}
		List<AttachmentRecord> current = attachmentMapper.findAttachmentRecordsForUpdate(attachId);
		if (current.isEmpty()) {
			throw ApiException.notFound("첨부파일을 찾을 수 없습니다.");
		}
		// [Collectors.toMap] 목록 → Map(순번 → 행). Function.identity() = 원소 자신을 값으로
		Map<Integer, AttachmentRecord> bySeq = current.stream()
				.collect(Collectors.toMap(AttachmentRecord::attachSeq, Function.identity()));
		for (Integer seq : seqs) {
			AttachmentRecord record = bySeq.get(seq);
			if (record == null || !record.isUsed()) {
				throw ApiException.notFound("삭제할 첨부파일을 찾을 수 없습니다. (순번 " + seq + ")");
			}
		}
		attachmentMapper.updateUseYn(attachId, seqs, USE_N, user.userId());
		return attachmentMapper.findAttachments(attachId);
	}

	/**
	 * @param attachSeq 있으면 그 파일 하나, null이면 사용 중인 파일 전체를 zip으로
	 */
	public AttachmentDownload downloadFiles(String attachId, Integer attachSeq) {
		requireAttachIdFormat(attachId);
		List<AttachmentRecord> files = attachmentMapper.findAttachmentRecords(attachId).stream()
				.filter(AttachmentRecord::isUsed)
				.toList();
		if (attachSeq != null) {
			AttachmentRecord file = files.stream()
					.filter(f -> f.attachSeq() == attachSeq)
					.findFirst()
					.orElseThrow(() -> ApiException.notFound("첨부파일을 찾을 수 없습니다."));
			requireStoredFile(file);
			return new AttachmentDownload(file.orgFileName(), file.fileSize(), out -> {
				try (InputStream in = fileStorage.open(file.svrFilePath(), file.svrFileName())) {
					in.transferTo(out); // 입력 스트림을 끝까지 읽어 출력 스트림에 쓴다
				}
			});
		}
		if (files.isEmpty()) {
			throw ApiException.notFound("다운로드할 첨부파일이 없습니다.");
		}
		// 응답을 쓰기 시작한 뒤에는 오류 메시지를 보낼 수 없으므로 파일이 모두 있는지 먼저 확인한다
		files.forEach(this::requireStoredFile);
		return new AttachmentDownload(ZIP_FILE_NAME, -1, out -> writeZip(files, out));
	}

	/** [ZipOutputStream] 항목(putNextEntry)마다 내용을 쓰면 압축해서 out으로 내보낸다 */
	private void writeZip(List<AttachmentRecord> files, OutputStream out) throws IOException {
		ZipOutputStream zip = new ZipOutputStream(out); // 항목 이름은 UTF-8 (한글 파일명 유지)
		Set<String> usedNames = new HashSet<>();
		for (AttachmentRecord file : files) {
			zip.putNextEntry(new ZipEntry(uniqueEntryName(file.orgFileName(), usedNames)));
			try (InputStream in = fileStorage.open(file.svrFilePath(), file.svrFileName())) {
				in.transferTo(zip);
			}
			zip.closeEntry();
		}
		// close() 대신 finish(): zip 끝맺음만 쓰고 응답 스트림은 서버(Tomcat)가 닫게 둔다
		zip.finish();
	}

	/** 같은 이름의 파일이 여러 개면 zip 안에서 겹치지 않게 "이름 (2).확장자" 로 바꾼다 (대소문자 무시) */
	private static String uniqueEntryName(String fileName, Set<String> usedNames) {
		String name = fileName;
		String extension = StringUtils.getFilenameExtension(fileName);
		String base = extension == null ? fileName : fileName.substring(0, fileName.length() - extension.length() - 1);
		for (int n = 2; !usedNames.add(name.toLowerCase(Locale.ROOT)); n++) {
			name = base + " (" + n + ")" + (extension == null ? "" : "." + extension);
		}
		return name;
	}

	/** 업로드 파일 1개 검사 → 원 파일명·확장자 */
	private UploadFile toUploadFile(MultipartFile file) {
		String orgFileName = originalFileName(file);
		if (orgFileName.isEmpty()) {
			throw ApiException.badRequest("파일명이 없는 파일은 올릴 수 없습니다.");
		}
		if (orgFileName.length() > FILE_NAME_MAX) {
			throw ApiException.badRequest("파일명은 " + FILE_NAME_MAX + "자 이내여야 합니다. (" + orgFileName + ")");
		}
		String extension = StringUtils.getFilenameExtension(orgFileName);
		extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
		if (extension.length() > EXTENSION_MAX) {
			throw ApiException.badRequest("'" + orgFileName + "' 파일의 확장자가 너무 깁니다.");
		}
		if (isBlockedExtension(extension)) {
			throw ApiException.badRequest("'" + orgFileName + "' : " + extension + " 파일은 올릴 수 없습니다.");
		}
		if (file.isEmpty()) {
			throw ApiException.badRequest("'" + orgFileName + "' 은(는) 빈 파일이라 올릴 수 없습니다.");
		}
		long maxFileSize = properties.maxFileSize().toBytes();
		if (file.getSize() > maxFileSize) {
			throw ApiException.badRequest("'" + orgFileName + "' 파일이 최대 용량(" + formatSize(maxFileSize) + ")을 초과했습니다.");
		}
		return new UploadFile(file, orgFileName, extension);
	}

	/** 브라우저에 따라 "C:\폴더\파일.pdf" 처럼 경로가 붙어 오기도 해서 마지막 이름만 쓴다 */
	private static String originalFileName(MultipartFile file) {
		String name = Objects.requireNonNullElse(file.getOriginalFilename(), "").replace('\\', '/');
		return name.substring(name.lastIndexOf('/') + 1).trim();
	}

	private boolean isBlockedExtension(String extension) {
		return !extension.isEmpty() && properties.blockedExtensions() != null
				&& properties.blockedExtensions().stream().anyMatch(blocked -> blocked.trim().equalsIgnoreCase(extension));
	}

	/** 첨부파일 ID 전체 용량 = 사용 중인 기존 파일 + 이번 업로드 파일 */
	private void validateTotalSize(List<AttachmentRecord> current, List<UploadFile> uploads) {
		long currentSize = current.stream().filter(AttachmentRecord::isUsed).mapToLong(AttachmentRecord::fileSize).sum();
		long uploadSize = uploads.stream().mapToLong(u -> u.file().getSize()).sum();
		long maxTotalSize = properties.maxTotalSize().toBytes();
		if (currentSize + uploadSize > maxTotalSize) {
			throw ApiException.badRequest("첨부파일 전체 용량이 최대 용량(" + formatSize(maxTotalSize) + ")을 초과했습니다. (기존 "
					+ formatSize(currentSize) + ", 추가 " + formatSize(uploadSize) + ")");
		}
	}

	/** 실제 파일이 저장소에 없으면 404 (DB 행만 있고 파일이 지워진 경우) */
	private void requireStoredFile(AttachmentRecord file) {
		if (!fileStorage.exists(file.svrFilePath(), file.svrFileName())) {
			log.warn("첨부파일의 실제 파일이 없음: {}/{} ({} {})", file.svrFilePath(), file.svrFileName(), file.attachId(), file.attachSeq());
			throw ApiException.notFound("'" + file.orgFileName() + "' 파일을 찾을 수 없습니다. 관리자에게 문의하세요.");
		}
	}

	private static void requireAttachIdFormat(String attachId) {
		if (attachId == null || !ATTACH_ID_PATTERN.matcher(attachId).matches()) {
			throw ApiException.badRequest("첨부파일 ID 형식이 올바르지 않습니다.");
		}
	}

	/**
	 * 트랜잭션이 롤백되면(DB 저장 실패 등) 이번에 저장한 파일을 지운다. 파일 저장은 DB 트랜잭션에 묶이지 않기 때문.
	 *
	 * [TransactionSynchronization] 현재 트랜잭션이 끝날 때 Spring이 호출해 주는 콜백.
	 *   afterCompletion(status): 커밋·롤백이 끝난 뒤 호출. status로 어느 쪽인지 안다.
	 *   @Transactional 메서드 안에서만 등록할 수 있다 (트랜잭션이 없으면 IllegalStateException).
	 */
	private void deleteFilesOnRollback(List<AttachmentRecord> stored) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_COMMITTED) {
					return;
				}
				for (AttachmentRecord file : stored) {
					try {
						fileStorage.delete(file.svrFilePath(), file.svrFileName());
					} catch (RuntimeException e) {
						log.warn("롤백된 업로드 파일 삭제 실패: {}/{}", file.svrFilePath(), file.svrFileName(), e);
					}
				}
			}
		});
	}

	/** 화면 메시지용 용량 표시: 20971520 → "20MB", 1572864 → "1.5MB" */
	static String formatSize(long bytes) {
		String[] units = {"B", "KB", "MB", "GB"};
		double size = bytes;
		int unit = 0;
		while (size >= 1024 && unit < units.length - 1) {
			size /= 1024;
			unit++;
		}
		String number = String.format(Locale.ROOT, "%.1f", size);
		return (number.endsWith(".0") ? number.substring(0, number.length() - 2) : number) + units[unit];
	}

	/** 검사를 마친 업로드 파일 (이 클래스 안에서만 쓰는 record) */
	private record UploadFile(MultipartFile file, String orgFileName, String extension) {
	}
}
