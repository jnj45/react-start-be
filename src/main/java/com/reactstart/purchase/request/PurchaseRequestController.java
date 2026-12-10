package com.reactstart.purchase.request;

import java.util.List;
import com.reactstart.common.security.CurrentUser;
import com.reactstart.common.security.LoginUser;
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
 * 구매요청 API (프론트 features/purchase/request/api.ts). 컨트롤러 작성법은 auth/AuthController.java 상단 참고.
 *   GET  /purchase-requests?reqDateFrom=&reqDateTo=&...   목록
 *   GET  /purchase-requests/{prNo}                        상세 (+ 첨부파일)
 *   GET  /purchase-requests/{prNo}/items                  품목 목록
 *   POST /purchase-requests                               등록 → 201 { prNo }
 *   PUT  /purchase-requests/{prNo}                        작성중 건 수정 → { prNo }
 */
@RestController
@RequestMapping("/purchase-requests")
public class PurchaseRequestController {

	private final PurchaseRequestService purchaseRequestService;

	public PurchaseRequestController(PurchaseRequestService purchaseRequestService) {
		this.purchaseRequestService = purchaseRequestService;
	}

	/** 쿼리스트링 → PurchaseRequestSearch record (같은 이름끼리 자동으로 들어간다) */
	@GetMapping
	public List<PurchaseRequest> search(PurchaseRequestSearch search) {
		return purchaseRequestService.search(search);
	}

	@GetMapping("/{prNo}")
	public PurchaseRequestDetailResponse detail(@PathVariable String prNo) {
		return purchaseRequestService.detail(prNo);
	}

	@GetMapping("/{prNo}/items")
	public List<PurchaseRequestItem> items(@PathVariable String prNo) {
		return purchaseRequestService.items(prNo);
	}

	/** @ResponseStatus(CREATED): 성공 시 200 대신 201 Created */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PurchaseRequestSaveResponse create(@CurrentUser LoginUser user,
			@RequestBody PurchaseRequestSaveRequest request) {
		return purchaseRequestService.create(user, request);
	}

	@PutMapping("/{prNo}")
	public PurchaseRequestSaveResponse update(@CurrentUser LoginUser user, @PathVariable String prNo,
			@RequestBody PurchaseRequestSaveRequest request) {
		return purchaseRequestService.update(user, prNo, request);
	}
}
