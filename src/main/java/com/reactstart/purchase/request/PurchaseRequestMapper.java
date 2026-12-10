package com.reactstart.purchase.request;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 구매요청 매퍼 (SQL: resources/mapper/purchase/request/PurchaseRequestMapper.xml) */
@Mapper
public interface PurchaseRequestMapper {

	List<PurchaseRequest> search(PurchaseRequestQuery query);

	PurchaseRequestDetail findDetail(String prNo);

	/** 수정 전 확인용. 같은 건을 동시에 수정하지 못하게 행을 잠근다 (FOR UPDATE, 트랜잭션 끝까지) */
	PurchaseRequestDetail findDetailForUpdate(String prNo);

	List<PurchaseRequestItem> findItems(String prNo);

	void insertRequest(PurchaseRequestRecord request);

	/** 회사·구매요청번호·구매요청자는 바꾸지 않는다 */
	void updateRequest(PurchaseRequestRecord request);

	void deleteItems(String prNo);

	void insertItems(String prNo, List<PurchaseRequestItem> items);
}
