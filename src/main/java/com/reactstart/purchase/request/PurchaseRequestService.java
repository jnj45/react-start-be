package com.reactstart.purchase.request;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import com.reactstart.common.docno.DocNoGenerator;
import com.reactstart.common.error.ApiException;
import com.reactstart.common.file.Attachment;
import com.reactstart.common.file.AttachmentService;
import com.reactstart.common.security.LoginUser;
import com.reactstart.purchase.request.PurchaseRequestSaveRequest.SaveAction;
import com.reactstart.purchase.request.PurchaseRequestSaveRequest.SaveItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 구매요청 조회·등록·수정 (규칙은 프론트 mocks/handlers/purchase.ts 상단과 같다)
 *
 * 등록
 *   - 구매요청번호: 'PR' + 등록 년월(YYYYMM) + 월별 일련번호 4자리 (DocNoGenerator)
 *   - action DRAFT → 상태 DRAFT(작성중), 품목 진행상태 '작성중' / REQUEST → REQUESTED(구매요청), '구매요청'
 *   - 구매요청자·요청부서는 로그인 사용자, 구매요청일자는 오늘
 *   - 납품기한·계약기간은 오늘 이후(오늘 포함). 계약기간은 단가계약(UNIT_PRICE)만 필수, 그 외는 비워서 저장
 * 수정
 *   - 구매요청자 본인만(403), 상태 DRAFT인 건만(409)
 *   - 회사·구매요청번호·구매요청자는 그대로. 품목은 보낸 목록으로 통째로 교체 (순번 1부터)
 *   - 첨부파일 ID를 비워 보내면 기존 값 유지
 * 첨부파일
 *   - 화면이 먼저 POST /attachments 로 파일을 올리고, 받은 attachId를 저장 요청에 담아 보낸다 (업로드된 적 있는 ID인지 확인)
 *   - 상세 조회 시 attach_id 의 사용 중인 파일 목록을 함께 돌려준다
 * 화면에서도 같은 검증을 하지만, 서버는 요청을 믿지 않고 반드시 다시 검증한다.
 */
@Service
public class PurchaseRequestService {

	private static final String DOC_TYPE = "PR";
	private static final String UNIT_PRICE = "UNIT_PRICE";
	private static final String STATUS_DRAFT = "DRAFT";
	private static final int PR_NAME_MAX = 200;
	private static final int REMARK_BYTES_MAX = 1000;

	private final PurchaseRequestMapper purchaseRequestMapper;
	private final AttachmentService attachmentService;
	private final DocNoGenerator docNoGenerator;
	private final Clock clock;

	public PurchaseRequestService(PurchaseRequestMapper purchaseRequestMapper, AttachmentService attachmentService,
			DocNoGenerator docNoGenerator, Clock clock) {
		this.purchaseRequestMapper = purchaseRequestMapper;
		this.attachmentService = attachmentService;
		this.docNoGenerator = docNoGenerator;
		this.clock = clock;
	}

	public List<PurchaseRequest> search(PurchaseRequestSearch search) {
		if (isBlank(search.reqDateFrom()) || isBlank(search.reqDateTo())) {
			throw ApiException.badRequest("구매요청일자를 입력하세요.");
		}
		LocalDate from = parseDate(search.reqDateFrom(), "구매요청일자");
		LocalDate to = parseDate(search.reqDateTo(), "구매요청일자");
		if (from.isAfter(to)) {
			throw ApiException.badRequest("시작일자는 종료일자 이전이거나 같아야 합니다.");
		}
		if (!to.isBefore(from.plusYears(1))) {
			throw ApiException.badRequest("구매요청일자는 1년 이내로 조회할 수 있습니다.");
		}
		return purchaseRequestMapper.search(PurchaseRequestQuery.of(search, from, to));
	}

	public PurchaseRequestDetailResponse findDetail(String prNo) {
		PurchaseRequestDetail detail = purchaseRequestMapper.findDetail(prNo);
		if (detail == null) {
			throw ApiException.notFound("구매요청을 찾을 수 없습니다.");
		}
		List<Attachment> attachments = isBlank(detail.attachId()) ? List.of() : attachmentService.findAttachments(detail.attachId());
		return new PurchaseRequestDetailResponse(detail, attachments);
	}

	public List<PurchaseRequestItem> findItems(String prNo) {
		return purchaseRequestMapper.findItems(prNo);
	}

	@Transactional
	public PurchaseRequestSaveResponse create(LoginUser user, PurchaseRequestSaveRequest request) {
		LocalDate today = LocalDate.now(clock);
		validate(request, request.company(), today);

		String prNo = docNoGenerator.next(DOC_TYPE, today);
		PurchaseRequestRecord record = toRecord(prNo, request, request.company().trim(), attachIdOrEmpty(request), user, today);
		purchaseRequestMapper.insertRequest(record);
		purchaseRequestMapper.insertItems(prNo, toItems(request));
		return new PurchaseRequestSaveResponse(prNo);
	}

	@Transactional
	public PurchaseRequestSaveResponse update(LoginUser user, String prNo, PurchaseRequestSaveRequest request) {
		PurchaseRequestDetail current = purchaseRequestMapper.findDetailForUpdate(prNo);
		if (current == null) {
			throw ApiException.notFound("구매요청을 찾을 수 없습니다.");
		}
		if (!current.requesterId().equals(user.userId())) {
			throw ApiException.forbidden("본인이 작성한 구매요청만 수정할 수 있습니다.");
		}
		if (!STATUS_DRAFT.equals(current.prStatus())) {
			throw ApiException.conflict("작성중 상태인 구매요청만 수정할 수 있습니다.");
		}

		LocalDate today = LocalDate.now(clock);
		// 회사는 바꿀 수 없으므로 기존 값으로 검증·저장한다
		validate(request, current.company(), today);
		String attachId = isBlank(request.attachId()) ? current.attachId() : attachIdOrEmpty(request);
		PurchaseRequestRecord record = toRecord(prNo, request, current.company(), attachId, user, today);
		purchaseRequestMapper.updateRequest(record);
		purchaseRequestMapper.deleteItems(prNo);
		purchaseRequestMapper.insertItems(prNo, toItems(request));
		return new PurchaseRequestSaveResponse(prNo);
	}

	/** 서버 측 검증. 규칙·메시지·순서는 프론트 목(mocks/handlers/purchase.ts validate)과 같다 */
	private void validate(PurchaseRequestSaveRequest r, String company, LocalDate today) {
		if (r.action() == null) {
			throw ApiException.badRequest("저장 구분이 없습니다.");
		}
		requireText(company, "회사");
		requireText(r.prName(), "구매요청명");
		requireText(r.itemType(), "품목구분");
		requireText(r.contractType(), "계약유형");
		requireText(r.reqType(), "요청구분");
		requireText(r.inOut(), "내/외자");
		requireText(r.currency(), "예산 통화");
		requireText(r.dueDate(), "납품기한");
		if (r.prName().trim().length() > PR_NAME_MAX) {
			throw ApiException.badRequest("구매요청명은 " + PR_NAME_MAX + "자 이내로 입력하세요.");
		}
		if (r.budget() == null || r.budget().signum() < 0) {
			throw ApiException.badRequest("예산 금액은 0 이상이어야 합니다.");
		}
		if (parseDate(r.dueDate(), "납품기한").isBefore(today)) {
			throw ApiException.badRequest("납품기한은 오늘 이후 날짜로 입력하세요.");
		}
		if (UNIT_PRICE.equals(r.contractType())) {
			if (isBlank(r.contractStart()) || isBlank(r.contractEnd())) {
				throw ApiException.badRequest("단가계약은 계약기간을 입력하세요.");
			}
			LocalDate start = parseDate(r.contractStart(), "계약 시작일");
			LocalDate end = parseDate(r.contractEnd(), "계약 종료일");
			if (start.isBefore(today) || end.isBefore(today)) {
				throw ApiException.badRequest("계약기간은 오늘 이후 날짜로 입력하세요.");
			}
			if (start.isAfter(end)) {
				throw ApiException.badRequest("계약 시작일은 종료일 이전이거나 같아야 합니다.");
			}
		}
		if (r.remark() != null && byteLength(r.remark()) > REMARK_BYTES_MAX) {
			throw ApiException.badRequest("비고는 1,000 Byte 이내로 입력하세요.");
		}
		if (r.items() == null || r.items().isEmpty()) {
			throw ApiException.badRequest("구매요청품목을 1건 이상 등록하세요.");
		}
		for (int i = 0; i < r.items().size(); i++) {
			SaveItem item = r.items().get(i);
			boolean qtyOk = item.qty() != null && item.qty().signum() > 0;
			if (!qtyOk || isBlank(item.deliveryPlace())) {
				throw ApiException.badRequest("구매요청품목 " + (i + 1) + "행의 요청수량·납품장소를 확인하세요.");
			}
			if (isBlank(item.itemCode()) || isBlank(item.itemName())) {
				throw ApiException.badRequest("구매요청품목 " + (i + 1) + "행의 품목을 확인하세요.");
			}
		}
		if (!isBlank(r.attachId())) {
			attachmentService.requireAttachId(r.attachId().trim());
		}
	}

	private static String attachIdOrEmpty(PurchaseRequestSaveRequest r) {
		return isBlank(r.attachId()) ? "" : r.attachId().trim();
	}

	/** 저장할 헤더 값: 구매요청일자 = 오늘, 단가계약이 아니면 계약기간 비움, 구매요청자 = 로그인 사용자 */
	private PurchaseRequestRecord toRecord(String prNo, PurchaseRequestSaveRequest r, String company,
			String attachId, LoginUser user, LocalDate today) {
		boolean unitPrice = UNIT_PRICE.equals(r.contractType());
		String status = r.action() == SaveAction.DRAFT ? STATUS_DRAFT : "REQUESTED";
		return new PurchaseRequestRecord(
				prNo,
				status,
				company,
				r.prName().trim(),
				r.itemType(),
				r.contractType(),
				r.reqType(),
				r.inOut(),
				r.currency(),
				r.budget(),
				LocalDate.parse(r.dueDate()),
				unitPrice ? LocalDate.parse(r.contractStart()) : null,
				unitPrice ? LocalDate.parse(r.contractEnd()) : null,
				user.userId(),
				user.userName(),
				user.deptName(),
				today,
				nullToEmpty(r.remark()),
				attachId,
				user.userId());
	}

	/** 요청 품목 → 저장할 품목 (순번 1부터, 구매진행상태는 저장 구분으로 결정) */
	private static List<PurchaseRequestItem> toItems(PurchaseRequestSaveRequest r) {
		String progressStatus = r.action() == SaveAction.DRAFT ? "작성중" : "구매요청";
		List<PurchaseRequestItem> items = new ArrayList<>();
		for (int i = 0; i < r.items().size(); i++) {
			SaveItem it = r.items().get(i);
			items.add(new PurchaseRequestItem(
					i + 1,
					progressStatus,
					it.itemCode(),
					it.itemName(),
					nullToEmpty(it.spec()),
					nullToEmpty(it.reqUnit()),
					nullToEmpty(it.orderUnit()),
					zeroIfNull(it.minOrderQty()),
					it.orderConvQty() == null ? BigDecimal.ONE : it.orderConvQty(),
					it.qty(),
					it.deliveryPlace().trim(),
					nullToEmpty(it.model()),
					nullToEmpty(it.remark())));
		}
		return items;
	}

	private static void requireText(String value, String label) {
		if (isBlank(value)) {
			throw ApiException.badRequest(label + "은(는) 필수입니다.");
		}
	}

	private static LocalDate parseDate(String value, String label) {
		try {
			return LocalDate.parse(value.trim()); // ISO 형식 'YYYY-MM-DD'
		} catch (DateTimeParseException e) {
			throw ApiException.badRequest(label + " 형식이 올바르지 않습니다.");
		}
	}

	/** 프론트 shared/utils/text.ts byteLength와 같은 규칙: ASCII 1Byte, 그 외(한글 등) 3Byte */
	private static int byteLength(String text) {
		return text.codePoints().map(cp -> cp <= 0x7f ? 1 : 3).sum();
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
	}

	private static BigDecimal zeroIfNull(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}
}
