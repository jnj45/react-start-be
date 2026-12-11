package com.reactstart.master.item;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * GET /items 품목검색 결과의 한 행 (프론트 features/master/item/types.ts 의 Item). @Schema 설명은 auth/LoginRequest 참고.
 * 수량은 소수가 있을 수 있어 BigDecimal (double은 0.1 + 0.2 같은 계산 오차가 있어 금액·수량에 쓰지 않는다)
 *
 * @param minOrderQty  최소발주수량
 * @param orderConvQty 발주환산수량 (신청단위 1개가 발주단위로 몇 개인지)
 */
public record Item(
		@Schema(description = "품목코드", example = "001019") String itemCode,
		@Schema(description = "품목명", example = "종합 건축 공사") String itemName,
		@Schema(description = "규격") String spec,
		@Schema(description = "신청단위") String reqUnit,
		@Schema(description = "발주단위") String orderUnit,
		@Schema(description = "최소발주수량") BigDecimal minOrderQty,
		@Schema(description = "발주환산수량 (신청단위 1개가 발주단위로 몇 개인지)") BigDecimal orderConvQty) {
}
