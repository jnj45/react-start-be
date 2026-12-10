package com.reactstart.purchase.request;

/** 등록·수정 결과: 구매요청번호 (등록이면 서버가 새로 채번한 번호) */
public record PurchaseRequestSaveResponse(String prNo) {
}
