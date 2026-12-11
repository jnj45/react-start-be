# 명명규칙 (Naming Rules)

react-start-be(Spring Boot 백엔드)의 파일·클래스·메서드·DB 이름 규칙입니다.
`CLAUDE.md`의 "명명규칙" 섹션은 요약이고, 이 문서에 상세 규칙과 예시를 둡니다.

- 기준일: 2026-12-11 (현재 소스 분석 후 결정한 내용 반영)
- 새 규칙을 정하거나 바꾸면 이 문서, `CLAUDE.md`, 코드를 함께 고칩니다.

---

## 1. 기본 원칙

| 원칙 | 내용 |
|---|---|
| 프론트와 같은 경로 | 업무 패키지 = 프론트 `features/<대메뉴>/<중메뉴>` |
| 같은 대상에는 이름 하나 | 이름이 여러 개로 갈리면 **DB 테이블명을 기준**으로 맞춘다 |
| 업무 동사 사용 | `get`/`post` 같은 HTTP 이름이나 `upsert` 같은 SQL 기법 이름 대신 하는 일을 이름으로 쓴다 |
| record 필드명 = JSON 키 | 요청·응답 record의 필드명이 그대로 API 명세와 프론트 타입의 기준이 된다 |

---

## 2. 패키지

- 루트: `com.reactstart`
- 영문 소문자, 단어 하나씩 (`purchase.request`, `master.item`)
- 업무 모듈: 프론트 `features/<대메뉴>/<중메뉴>`와 같은 경로

| 패키지 | 내용 |
|---|---|
| `auth` | 로그인·OTP |
| `menu` · `code` · `grid` | 메뉴·즐겨찾기 / 공통코드 / 그리드 개인화 |
| `master.item` | 품목 마스터 |
| `purchase.request` | 구매요청 (업무 모듈 표준 예시) |
| `system.message` | 메시지관리 (다국어 메시지 + 캐시) |
| `common.<기능>` | 공통 기능: `config` · `error` · `security` · `sql` · `file` · `docno` |

---

## 3. 파일·클래스

클래스명은 PascalCase입니다. **도메인 접두어**(모듈 이름)를 붙이는 것이 원칙이고, 상황에 따라 생략할 수 있습니다.
예: `PurchaseRequestController`, `GridSettingService` / 생략한 예: `Item`, `Totp`, `LoginRequest`

### 3.1 계층 컴포넌트

| 접미어 | 역할 | 예 |
|---|---|---|
| `Controller` | 요청을 받아 서비스 호출만 | `PurchaseRequestController` |
| `Service` | 업무 규칙·검증·`@Transactional` | `PurchaseRequestService` |
| `Mapper` | SQL 호출 인터페이스 (MyBatis) | `PurchaseRequestMapper` |
| `Mapper.xml` | SQL. `resources/mapper/<패키지 경로>/<이름>Mapper.xml` (**패키지 경로와 반드시 일치**) | `mapper/purchase/request/PurchaseRequestMapper.xml`, `mapper/common/file/AttachmentMapper.xml` |

### 3.2 데이터 타입 (record)

| 역할 | 이름 | 예 |
|---|---|---|
| 요청 본문 (POST/PUT body) | `XxxRequest` | `LoginRequest`, `OtpVerifyRequest`, `PurchaseRequestSaveRequest` |
| 응답 본문 (조회 결과 외) | `XxxResponse` | `LoginResponse`, `PurchaseRequestSaveResponse`, `PurchaseRequestDetailResponse`, `ErrorResponse` |
| 쿼리스트링 검색조건 | `XxxSearch` | `ItemSearch`, `PurchaseRequestSearch` |
| 조회 결과 (화면에 나감) | 도메인 명사 | `Item`, `CodeItem`, `MenuNode`, `PurchaseRequest`, `PurchaseRequestItem`, `Attachment`, `AuthUser` |
| 내부용 단건 타입 (DB 행·매퍼 저장 파라미터) | `XxxRecord` (**`Row`는 쓰지 않음**) | `MenuRecord`, `PurchaseRequestRecord` |
| 매퍼 조회 파라미터 (검색조건을 SQL용으로 변환) | `XxxQuery` | `PurchaseRequestQuery` |
| 설정값 바인딩 (`@ConfigurationProperties`) | `XxxProperties` | `JwtProperties`, `OtpProperties` |
| 중첩 타입 | 바깥 클래스 안의 짧은 이름 | `PurchaseRequestSaveRequest.SaveAction`(enum), `.SaveItem` |

- 같은 대상에 이름이 여러 개면 테이블명 기준: `attachment` 테이블 → `Attachment`, `AttachmentMapper`, `findAttachments`
- 사용자 타입 세 개는 목적이 달라 따로 둔다
  - `LoginUser`: 토큰에서 꺼낸 로그인 사용자 (`@CurrentUser` 파라미터)
  - `AuthUser`: `GET /auth/me` 응답
  - `UserAccount`: `app_user` 테이블 조회 결과

### 3.3 공통 컴포넌트

| 형태 | 용도 | 예 |
|---|---|---|
| `XxxConfig` | `@Configuration` 설정 클래스 | `SecurityConfig`, `WebConfig`, `OpenApiConfig` |
| 행위자 명사 (`-Generator`, `-Provider` …) | 기능 하나를 맡는 컴포넌트 | `DocNoGenerator`, `JwtTokenProvider`, `Totp` |
| `XxxHandler`, `XxxResolver` | Spring 인터페이스 구현 | `GlobalExceptionHandler`, `JsonSecurityErrorHandler`, `CurrentUserArgumentResolver` |
| `XxxException` | 예외 | `ApiException` |
| 명사 (static 메서드만) | 유틸리티 | `SqlSearch` |
| 명사 | 어노테이션 | `@CurrentUser` |

### 3.4 테스트 클래스

| 이름 | 종류 | 예 |
|---|---|---|
| `XxxApiTest` | 통합 테스트. `ApiTestSupport` 상속, 로컬 DB 사용, 테스트마다 롤백 | `AuthApiTest`, `PurchaseRequestApiTest`, `CommonApiTest` |
| `XxxTest` | 단위 테스트 | `TotpTest` |
| `XxxTestSupport` | 테스트 공통 부모 | `ApiTestSupport` |

- 예외: `OpenApiDocsTest`는 서버를 띄워 API 문서(JSON)를 검사하므로 `ApiTestSupport`를 상속하지만, 업무 API 테스트가 아니라서 `ApiTest`를 붙이지 않습니다.

---

## 4. 메서드

메서드명은 camelCase입니다.

### 4.1 조회

| 구분 | 이름 | 예 |
|---|---|---|
| 화면의 목록 검색 (검색조건 있음) | `search` | `ItemController.search`, `PurchaseRequestController.search` |
| 단건 데이터 조회 | `find` + 단수명 | `findDetail`, `findGridSetting`, `findMe`, `findUser`, `findLayout` |
| 복수 데이터 조회 | `find` + 복수명 | `findItems`, `findCodes`, `findMenus`, `findFavorites`, `findAttachments` |

- `get`, `list`, `select`나 HTTP 메서드 이름은 쓰지 않습니다.
- `findAll…`, `findBy…` 대신 `find` + 대상 이름으로 짓습니다 (`findAllMenus` → `findMenus`, `findByRef` → `findAttachments`).

### 4.2 저장·삭제 (Controller·Service)

| 동작 | 이름 | 예 |
|---|---|---|
| 등록 (POST, 201) | `create` | `PurchaseRequestController.create` |
| 수정 (PUT) | `update` | `PurchaseRequestController.update` |
| 관계 추가 / 해제 | `addXxx` / `removeXxx` | `addFavorite`, `removeFavorite` |
| 개인설정 저장 / 초기화 (있으면 덮어씀) | `save` / `reset` | `GridSettingController.save`, `reset` |
| 인증 동작 | 동사 | `login`, `verifyOtp`, `logout` |

### 4.3 Controller ↔ Service

**컨트롤러와 서비스의 public 메서드 이름은 같게** 짓습니다.

```java
// 컨트롤러                                   // 서비스
public List<MenuNode> findMenus(...)    →    menuService.findMenus(user)
public PurchaseRequestDetailResponse findDetail(...) → purchaseRequestService.findDetail(prNo)
```

### 4.4 Mapper (인터페이스 메서드명 = XML의 id)

| 접두어 | 의미 | 예 |
|---|---|---|
| `find` | SELECT (단건·복수는 4.1 규칙) | `findUser`, `findCodes`, `findItems`, `findMenus` |
| `findXxxForUpdate` | `SELECT … FOR UPDATE` (수정 전 행 잠금) | `findDetailForUpdate`, `findOtpChallengeForUpdate` |
| `search` | 화면 검색조건 목록 | `ItemMapper.search`, `PurchaseRequestMapper.search` |
| `count` | 건수 | `countValidTrustedDevice` |
| `has` | 존재 여부 (boolean, 4.5 규칙) | `hasCodeGroup` |
| `insert` / `update` / `delete` | 쓰기 | `insertRequest`, `updateRequest`, `insertItems`, `deleteItems`, `deleteExpiredOtpChallenges` |
| 기능 동사 (`save`, `register` …) | `INSERT … ON CONFLICT` 같은 복합 쓰기 | `saveLayout`, `savePendingSecret`, `registerOtpSecret` |

- **`upsert`라는 이름은 쓰지 않습니다.** SQL 기법이 아니라 하는 일로 짓습니다.
- XML `<sql>` 조각 id: `xxxColumns` (`listColumns`, `detailColumns`)

### 4.5 boolean을 돌려주는 메서드

`is` 또는 `has` 접두어를 붙입니다.

| 예 | 위치 |
|---|---|
| `isAdmin()` | `LoginUser` |
| `isScreen()` | `MenuRecord` |
| `isRegistered()` | `UserOtp` |
| `isTrustedDevice(...)`, `isMatch(...)`, `isBlank(...)` | 서비스·`Totp` 내부 메서드 |
| `hasCodeGroup(...)` | `CodeMapper` |

예외:
- **record 필드**는 JSON 키·DB 컬럼과 이름을 맞추므로 `is`를 붙이지 않습니다 (`rememberDevice`, `otpEnabled`, `adminOnly`, `expired`).
- **Spring 인터페이스 구현 메서드**는 정해진 이름을 따릅니다 (`supportsParameter`).

### 4.6 그 외 메서드

| 형태 | 용도 | 예 |
|---|---|---|
| `toXxx` | 타입 변환 | `toAuthUser`, `toLoginUser`, `toRecord`, `toItems` |
| `of` / `from` | 정적 팩토리 (변환해서 만들기) | `PurchaseRequestQuery.of`, `LoginUser.from` |
| 상태 이름 | 정적 팩토리 (결과·상태별로 만들기) | `LoginResponse.ok`, `otpRequired`, `otpSetupRequired` / `ApiException.badRequest`, `notFound`, `conflict` |
| `validate` | 업무 규칙 검증 묶음 | `PurchaseRequestService.validate` |
| `requireXxx` | 조건 검사, 어기면 예외 | `requireText` |
| 값 보정 | null·형식 처리 | `nullToEmpty`, `zeroIfNull`, `parseDate` |
| `handleXxx` | 예외 처리 (`@ExceptionHandler`) | `handleApi`, `handleValidation`, `handleNotReadable` |
| 반환 타입 명사 | `@Bean` 메서드 | `securityFilterChain`, `passwordEncoder`, `jwtEncoder`, `clock`, `openAPI` |
| 행위 동사 | 기능 컴포넌트 | `DocNoGenerator.next`, `JwtTokenProvider.issue`, `Totp.generateSecret`, `Totp.verify` |
| `buildXxx` | 조립 | `MenuService.buildTree` |

### 4.7 테스트 메서드

한국어 **명사형**으로, 단어 사이에 밑줄을 넣습니다. 무엇을 확인하는지가 이름에 드러나게 씁니다.

| 좋음 (명사형) | 피함 (서술형) |
|---|---|
| `등록_시_로그인_사용자_저장과_목록_조회` | `등록하면_로그인_사용자로_저장되고_목록에_조회된다` |
| `일반사용자_시스템관리_메뉴_미노출` | `일반사용자는_시스템관리_메뉴가_없다` |
| `토큰_없는_API_문서_열람` | `문서는_토큰_없이_열린다` |

---

## 5. 필드·변수·상수

| 대상 | 규칙 | 예 |
|---|---|---|
| 필드·변수 | camelCase. record 필드명이 JSON 키 | `prNo`, `reqDate`, `itemCode` |
| Y/N 값 | `Yn` 접미어 | `useYn` |
| 부분일치 검색값 (이스케이프한 LIKE 패턴) | `Like` 접미어 | `itemCodeLike`, `itemNameLike` |
| 상수 | UPPER_SNAKE (`static final`) | `BUSINESS_ZONE`, `BEARER_AUTH`, `STATUS_DRAFT` |
| 최대·최소 상수 | **`MAX`·`MIN`은 뒤에** | `PR_NAME_MAX`, `REMARK_BYTES_MAX`, `GRID_ID_LENGTH_MAX`, `DRIFT_STEPS_MAX` |
| 공통코드·참조 구분값 | 의미 접두어 + 값 | `STATUS_DRAFT`, `REF_PURCHASE_REQUEST`, `CLAIM_ROLE` |

---

## 6. URL·JSON

| 대상 | 규칙 | 예 |
|---|---|---|
| context-path | `/api` (컨트롤러 매핑에는 붙이지 않음) | |
| 리소스 경로 | kebab-case **복수** 명사 | `/purchase-requests`, `/grid-settings`, `/items`, `/codes`, `/menus`, `/favorites` |
| 경로 변수 | camelCase | `{prNo}`, `{gridId}`, `{menuId}`, `{groupCode}` |
| 하위 목록 | `/{상위키}/복수명` | `/purchase-requests/{prNo}/items` |
| 동작 (리소스로 표현하기 어려운 것) | 동사 경로 | `/auth/login`, `/auth/logout`, `/auth/otp/verify`, `/auth/me` |
| JSON 키 | record 필드명 그대로 (camelCase) | `{ "prNo": "...", "reqDate": "2026-12-11" }` |
| operationId (API 문서) | 자동으로 `<도메인><메서드명>`. 메서드명에 도메인이 이미 있으면 메서드명 그대로. 프론트 코드 생성(orval) 시 함수·훅 이름이 된다 | `purchaseRequestSearch`, `itemSearch`, `gridSettingSave`, `findCodes`, `findMenus` |

---

## 7. DB·리소스 파일

### 7.1 테이블·컬럼

| 대상 | 규칙 | 예 |
|---|---|---|
| 테이블 | snake_case **단수형** | `app_user`, `purchase_request`, `purchase_request_item`, `attachment`, `doc_no_seq` |
| 상세(자식) 테이블 | `<상위 테이블>_<자식>` | `purchase_request_item` |
| 컬럼 | snake_case. 자바 필드(camelCase)와 자동 매핑 | `req_date` ↔ `reqDate` |
| 컬럼 접미어 | `_id`(식별자) · `_code`(코드값) · `_no`(문서번호) · `_yn`(Y/N) · `_date`(일자, DATE) · `_at`(시각, TIMESTAMPTZ) | `user_id`, `group_code`, `pr_no`, `use_yn`, `req_date`, `created_at` |
| 작성·수정 정보 | `created_at`, `created_by`, `updated_at`, `updated_by` | |

### 7.2 제약조건·인덱스

| 대상 | 규칙 | 예 |
|---|---|---|
| PK | `<테이블>_pkey` (PostgreSQL 자동 이름) | `attachment_pkey` |
| FK | `<테이블>_<컬럼>_fkey` (자동 이름) | |
| NOT NULL | `<테이블>_<컬럼>_not_null` (PostgreSQL 18 자동 이름) | `attachment_file_id_not_null` |
| 인덱스 | `ix_<테이블>_<컬럼 또는 용도>` | `ix_purchase_request_req_date`, `ix_attachment_ref` |

- 테이블 이름을 바꾸면 위 이름들은 따라 바뀌지 않으므로 마이그레이션에서 함께 바꿉니다 (예: `V3`, `V4`).

### 7.3 리소스 파일

| 대상 | 규칙 | 예 |
|---|---|---|
| 스키마·기준데이터 마이그레이션 | `db/migration/V<n>__snake_case_설명.sql`. **이미 적용된 파일은 수정 금지**, 변경은 새 번호로 | `V1__init_schema.sql`, `V3__rename_attach_file_to_attachment.sql` |
| 로컬 샘플데이터 | `db/sample/R__sample_data.sql` (반복 실행) | |
| MyBatis XML | `mapper/<패키지 경로>/<이름>Mapper.xml` | `mapper/common/docno/DocNoMapper.xml` |
| 설정 | `application.yml`, `application-<프로필>.yml` | `application-local.yml`, `application-prod.yml` |

---

## 8. 새 업무 모듈 예시

예) 프론트 메뉴 "영업 > 수주" (`features/sales/order`), 테이블 `sales_order`, `sales_order_item`

| 구분 | 이름 |
|---|---|
| 패키지 | `com.reactstart.sales.order` |
| 컨트롤러 / 서비스 / 매퍼 | `SalesOrderController` / `SalesOrderService` / `SalesOrderMapper` |
| XML | `resources/mapper/sales/order/SalesOrderMapper.xml` |
| 검색조건 / 목록 행 | `SalesOrderSearch` / `SalesOrder` |
| 상세 / 상세 응답 / 품목 행 | `SalesOrderDetail` / `SalesOrderDetailResponse` / `SalesOrderItem` |
| 저장 요청 / 저장 응답 | `SalesOrderSaveRequest` / `SalesOrderSaveResponse` |
| 매퍼 파라미터 | `SalesOrderQuery`(조회), `SalesOrderRecord`(저장) |
| 통합 테스트 | `SalesOrderApiTest` |
| URL | `GET /sales-orders`, `GET /sales-orders/{orderNo}`, `GET /sales-orders/{orderNo}/items`, `POST /sales-orders`, `PUT /sales-orders/{orderNo}` |
| Controller·Service 메서드 | `search`, `findDetail`, `findItems`, `create`, `update` |
| Mapper 메서드 | `search`, `findDetail`, `findDetailForUpdate`, `findItems`, `insertOrder`, `updateOrder`, `insertItems`, `deleteItems` |

---

## 9. 결정 이력

### 2026-12-11

| # | 항목 | 결정 | 적용 내용 |
|---|---|---|---|
| 1 | 조회 메서드 이름 | 목록 검색 `search`, 단건 `find단수명`, 복수 `find복수명` | `me`→`findMe`, `codes`→`findCodes`, `find`→`findGridSetting`, `menus`→`findMenus`, `favorites`→`findFavorites`, `detail`→`findDetail`, `items`→`findItems`, `findAllMenus`→`findMenus`, `findByRef`→`findAttachments` |
| 2 | 검색조건 있는 목록 | `search` 유지 | |
| 3 | Controller·Service 이름 | 통일 | `MenuService.menusFor`→`findMenus` |
| 4 | upsert 매퍼 동사 | 쓰지 않고 기능 동사 | `upsertLayout`→`saveLayout` |
| 5 | XML 위치 | 패키지 경로와 일치 | `mapper/common/*.xml`→`mapper/common/file/`, `mapper/common/docno/` |
| 6 | 같은 대상의 여러 이름 | 테이블명 기준 | 테이블 `attach_file`→`attachment`(V3·V4), `AttachFileMapper`→`AttachmentMapper` |
| 7 | 내부 단건 타입 | `Row` 대신 `Record` | `MenuRow`→`MenuRecord` |
| 8 | 도메인 접두어 | 원칙이되 상황에 따라 생략 가능 | |
| 9 | `LoginUser`·`AuthUser`·`UserAccount` | 목적이 달라 유지 | |
| 10 | 상수의 MAX·MIN | 뒤에 | `MAX_GRID_ID_LENGTH`→`GRID_ID_LENGTH_MAX`, `REMARK_MAX_BYTES`→`REMARK_BYTES_MAX`, `DRIFT_MAX_STEPS`→`DRIFT_STEPS_MAX` |
| 11 | boolean 메서드 | `is`·`has` 접두어 | `registered`→`isRegistered`, `existsGroup`→`hasCodeGroup`, `matches`→`isMatch` |
| 12 | 테스트 메서드 | 명사형 | 서술형 17개 변경 |
