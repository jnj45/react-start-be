package com.reactstart.purchase.request;

import java.util.List;
import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 구매요청 API (프론트 features/purchase/request/api.ts). 컨트롤러·API 문서 어노테이션 작성법은 auth/AuthController.java 상단 참고.
 *   GET  /purchase-requests?reqDateFrom=&reqDateTo=&...   목록
 *   GET  /purchase-requests/{prNo}                        상세 (+ 첨부파일)
 *   GET  /purchase-requests/{prNo}/items                  품목 목록
 *   POST /purchase-requests                               등록 → 201 { prNo }
 *   PUT  /purchase-requests/{prNo}                        작성중 건 수정 → { prNo }
 */
@Tag(name = "구매요청", description = "구매요청 조회·등록·수정")
@RestController
@RequestMapping("/purchase-requests")
public class PurchaseRequestController {

	private final PurchaseRequestService purchaseRequestService;

	public PurchaseRequestController(PurchaseRequestService purchaseRequestService) {
		this.purchaseRequestService = purchaseRequestService;
	}

	/**
	 * 쿼리스트링 → PurchaseRequestSearch record (같은 이름끼리 자동으로 들어간다)
	 * 문서에는 record 필드가 쿼리 파라미터 하나하나로 펼쳐져 나온다 (application.yml springdoc.default-flat-param-object)
	 */
	@Operation(summary = "구매요청 목록", description = """
			구매요청일자 `reqDateFrom`~`reqDateTo`는 필수이고 1년 이내로만 조회할 수 있습니다.
			코드 조건은 값이 있으면 일치, 빈 값이면 전체. 문자 조건은 부분 일치(대소문자 무시).
			""")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "400", description = "구매요청일자 누락, 시작일 > 종료일, 1년 초과")
	@GetMapping
	public List<PurchaseRequest> search(PurchaseRequestSearch search) {
		return purchaseRequestService.search(search);
	}

	@Operation(summary = "구매요청 상세", description = "헤더와 첨부파일 목록. 품목은 **GET /purchase-requests/{prNo}/items**")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "404", description = "없는 구매요청번호")
	@GetMapping("/{prNo}")
	public PurchaseRequestDetailResponse findDetail(
			@Parameter(description = "구매요청번호", example = "PR2026120001") @PathVariable String prNo) {
		return purchaseRequestService.findDetail(prNo);
	}

	@Operation(summary = "구매요청 품목 목록", description = "순번 순. 없는 구매요청번호면 빈 배열")
	@GetMapping("/{prNo}/items")
	public List<PurchaseRequestItem> findItems(
			@Parameter(description = "구매요청번호", example = "PR2026120001") @PathVariable String prNo) {
		return purchaseRequestService.findItems(prNo);
	}

	/** @ResponseStatus(CREATED): 성공 시 200 대신 201 Created (문서에도 201로 표시된다) */
	@Operation(summary = "구매요청 등록", description = """
			`action`이 `DRAFT`면 작성중, `REQUEST`면 구매요청 상태로 저장합니다.
			구매요청번호는 서버가 새로 매기고, 구매요청자·요청부서는 로그인 사용자, 구매요청일자는 오늘로 서버가 정합니다.
			""")
	@ApiResponse(responseCode = "400", description = "필수값·날짜·품목 검증 실패 (사유는 message)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PurchaseRequestSaveResponse create(@CurrentUser LoginUser user,
			@RequestBody PurchaseRequestSaveRequest request) {
		return purchaseRequestService.create(user, request);
	}

	@Operation(summary = "구매요청 수정 (작성중 건)", description = """
			본인이 작성한 **작성중** 건만 수정할 수 있습니다. 품목은 보낸 목록으로 모두 바뀝니다.
			회사(`company`)는 바꿀 수 없어 보내도 무시합니다.
			""")
	@ApiResponse(responseCode = "200", description = "성공")
	@ApiResponse(responseCode = "400", description = "필수값·날짜·품목 검증 실패 (사유는 message)")
	@ApiResponse(responseCode = "403", description = "본인이 작성한 구매요청이 아님")
	@ApiResponse(responseCode = "404", description = "없는 구매요청번호")
	@ApiResponse(responseCode = "409", description = "작성중 상태가 아님")
	@PutMapping("/{prNo}")
	public PurchaseRequestSaveResponse update(@CurrentUser LoginUser user,
			@Parameter(description = "구매요청번호", example = "PR2026120001") @PathVariable String prNo,
			@RequestBody PurchaseRequestSaveRequest request) {
		return purchaseRequestService.update(user, prNo, request);
	}
}
