package com.reactstart.purchase.request;

import java.util.List;
import com.reactstart.common.file.Attachment;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /purchase-requests/{prNo} 응답 (프론트 types.ts 의 PurchaseRequestDetail)
 *
 * [@JsonUnwrapped] detail의 필드들을 한 단계 감싸지 않고 바로 펼쳐서 JSON에 쓴다.
 *   → { "prNo": ..., "prName": ..., ..., "attachments": [...] }  (detail 이라는 키는 생기지 않는다)
 *   API 문서에도 펼쳐진 모양으로 나온다. 펼쳐지는 필드의 설명은 PurchaseRequestDetail의 @Schema.
 */
@Schema(description = "구매요청 상세 + 첨부파일")
public record PurchaseRequestDetailResponse(
		@JsonUnwrapped PurchaseRequestDetail detail,
		@Schema(description = "첨부파일 목록") List<Attachment> attachments) {
}
