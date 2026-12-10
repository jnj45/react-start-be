package com.reactstart.purchase.request;

import java.util.List;
import com.reactstart.common.file.Attachment;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * GET /purchase-requests/{prNo} 응답 (프론트 types.ts 의 PurchaseRequestDetail)
 *
 * [@JsonUnwrapped] detail의 필드들을 한 단계 감싸지 않고 바로 펼쳐서 JSON에 쓴다.
 *   → { "prNo": ..., "prName": ..., ..., "attachments": [...] }  (detail 이라는 키는 생기지 않는다)
 */
public record PurchaseRequestDetailResponse(
		@JsonUnwrapped PurchaseRequestDetail detail,
		List<Attachment> attachments) {
}
