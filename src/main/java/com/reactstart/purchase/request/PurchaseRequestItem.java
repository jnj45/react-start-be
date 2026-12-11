package com.reactstart.purchase.request;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /purchase-requests/{prNo}/items 품목의 한 행 (프론트 types.ts 의 PurchaseRequestItem). @Schema 설명은 auth/LoginRequest 참고.
 * 저장할 때도 같은 모양으로 매퍼에 넘긴다 (PurchaseRequestService.toItems).
 *
 * @param progressStatus 구매진행상태 (표시용 이름. 예: 작성중, 구매요청)
 * @param qty            요청수량
 */
public record PurchaseRequestItem(
		@Schema(description = "순번 (1부터)", example = "1") int seq,
		@Schema(description = "구매진행상태 (코드가 아닌 표시용 이름)", example = "작성중") String progressStatus,
		@Schema(description = "품목코드", example = "001019") String itemCode,
		@Schema(description = "품목명") String itemName,
		@Schema(description = "규격") String spec,
		@Schema(description = "신청단위") String reqUnit,
		@Schema(description = "발주단위") String orderUnit,
		@Schema(description = "최소발주수량") BigDecimal minOrderQty,
		@Schema(description = "발주환산수량") BigDecimal orderConvQty,
		@Schema(description = "요청수량") BigDecimal qty,
		@Schema(description = "납품장소") String deliveryPlace,
		@Schema(description = "모델") String model,
		@Schema(description = "비고") String remark) {
}
