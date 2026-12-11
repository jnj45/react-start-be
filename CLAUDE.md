# CLAUDE.md

사내 B2B 업무 시스템 React 프론트(`../react-start`)의 백엔드 API 서버 (Spring Boot).
**API 명세의 기준은 이 서버다.** springdoc이 컨트롤러·record에서 OpenAPI 명세를 만들고, 프론트는 이 문서를 보고(또는 코드 생성으로) 맞춘다.
- Swagger UI http://localhost:8080/api/swagger-ui.html · 명세 JSON http://localhost:8080/api/v3/api-docs (운영 `prod` 프로필에서는 꺼짐)

## 명령어 (Gradle Wrapper 사용, 로컬 gradle 설치 불필요)
- `./gradlew bootRun` 개발 서버 (http://localhost:8080/api) · `./gradlew test` 테스트 · `./gradlew build` 빌드
- 로컬 설정: `src/main/resources/application-local.yml`(커밋 금지). 없으면 `application-local.yml.example`을 복사해 DB 비밀번호·JWT 키 입력
- 통합 테스트(`*ApiTest`)는 로컬 DB(도커 PostgreSQL `react-start`)와 샘플데이터를 사용하고, 테스트마다 롤백한다

## 기술 스택
| 영역 | 라이브러리 |
|---|---|
| 언어/빌드 | Java 25 (Gradle toolchain), Gradle 9 (Groovy DSL) |
| 프레임워크 | Spring Boot 4.2 (Spring MVC, Jackson 3 = `tools.jackson.*`) |
| 보안 | Spring Security 7 + OAuth2 Resource Server(JWT, HS256), BCrypt |
| DB | PostgreSQL 18, MyBatis 3.5 (mybatis-spring-boot-starter 4.1 — Boot BOM 밖이라 `build.gradle`에 버전 고정), Flyway |
| API 문서 | springdoc-openapi 3.2 (OpenAPI 3.1 + Swagger UI) — Boot BOM 밖이라 `build.gradle`에 버전 고정 |
| 테스트 | JUnit 5, AssertJ, MockMvc |
- 의존성 추가는 `build.gradle`에. Spring 계열은 버전을 적지 않음(BOM). 그 외는 정확한 버전 고정
- Spring Boot 버전을 올릴 때는 MyBatis 스타터·springdoc 호환 버전을 함께 확인

## 패키지 구조 (`com.reactstart`)
```
common/     error(ApiException, 전역 예외 처리) · security(SecurityConfig, JWT, @CurrentUser)
            config(WebConfig, Clock, OpenApiConfig) · sql(SqlSearch) · file(첨부파일) · docno(문서번호 채번)
auth/       로그인·OTP (Totp, AuthService)
menu/ code/ grid/        메뉴·즐겨찾기 / 공통코드 / 그리드 개인화
master/item/             품목 마스터
purchase/request/        구매요청 (업무 모듈 예시)
system/message/          메시지관리 (다국어 메시지 + 메모리 캐시 MessageCache)
resources/
  mapper/<모듈 경로>/XxxMapper.xml    MyBatis SQL
  db/migration/V*__*.sql             스키마·기준데이터 (모든 환경)
  db/sample/R__sample_data.sql       로컬 샘플데이터 (local 프로필만)
```

### 업무 모듈 규칙
- 패키지는 프론트 `features/<대메뉴>/<중메뉴>`와 같은 경로 (예: `purchase.request`). 영문 소문자
- 파일: `XxxController` → `XxxService` → `XxxMapper`(+ `resources/mapper/.../XxxMapper.xml`). 클래스명은 도메인 접두어가 원칙 (상황에 따라 생략 가능)
- 요청·응답·조회 결과 타입은 **record**. 필드명이 곧 JSON 키이자 프론트 타입의 기준
- 컨트롤러: 요청 받아 서비스 호출만. 서비스: 업무 규칙·검증·`@Transactional`. 매퍼: SQL만
- **새 API 추가** = 컨트롤러·서비스·매퍼·XML + API 문서 어노테이션 작성 → Swagger UI에서 확인 후 프론트에 공유. `SecurityConfig`는 공개 API일 때만 수정

## 명명규칙 (상세·예시·결정 이력: `docs/Naming-Rules.md`)
### 파일·클래스
| 구분 | 규칙 | 예 |
|---|---|---|
| 계층 | `<도메인>Controller`·`Service`·`Mapper`. XML은 `resources/mapper/<패키지 경로>/<도메인>Mapper.xml` (경로 일치 필수) | `common/file/AttachmentMapper.xml` |
| 요청 본문 / 응답 본문 | `XxxRequest` / `XxxResponse` | `LoginRequest`, `PurchaseRequestSaveResponse` |
| 쿼리스트링 검색조건 | `XxxSearch` | `PurchaseRequestSearch` |
| 조회 결과 (화면에 나감) | 도메인 명사 | `Item`, `CodeItem`, `MenuNode`, `PurchaseRequestItem` |
| 내부용 단건 타입 (DB 행·매퍼 파라미터) | `XxxRecord` (`Row` 안 씀). 매퍼 조회 파라미터는 `XxxQuery` | `MenuRecord`, `PurchaseRequestRecord`, `PurchaseRequestQuery` |
| 설정값 바인딩 | `XxxProperties` | `JwtProperties` |
| 테스트 | 통합 `XxxApiTest`(`ApiTestSupport` 상속) / 단위 `XxxTest` | `PurchaseRequestApiTest`, `TotpTest` |
- 같은 대상에 이름이 여러 개면 **테이블명 기준** (`attachment` 테이블 → `Attachment`, `AttachmentMapper`)
- `LoginUser`(토큰의 사용자) · `AuthUser`(`/auth/me` 응답) · `UserAccount`(DB 행)는 목적이 달라 따로 둔다

### 메서드
- **조회**: 화면 목록 검색 = `search` · 단건 = `find단수명` · 복수 = `find복수명` (예: `findDetail`, `findItems`, `findCodes`). `get`이나 HTTP 메서드명은 쓰지 않음
- **컨트롤러와 서비스의 public 메서드 이름은 같게** (컨트롤러 `findMenus` → 서비스 `findMenus`)
- 저장: 등록 `create` · 수정 `update` · 관계 추가/해제 `addXxx`/`removeXxx` · 개인설정 `save`/`reset`
- 매퍼: SELECT는 `find`·`search` (행 잠금 `SELECT … FOR UPDATE`는 `findXxxForUpdate`), 쓰기는 `insert`·`update`·`delete`. `INSERT … ON CONFLICT`도 `upsert` 대신 기능 동사(`save`, `register` …)
- boolean을 돌려주는 메서드는 `is`·`has` 접두어 (`isAdmin`, `hasCodeGroup`). record 필드(JSON 키·컬럼과 맞춤)와 Spring 인터페이스 구현 메서드는 예외
- 변환 `toXxx` · 정적 팩토리 `of`/`from` · 검증 `validate`/`requireXxx`(위반 시 예외) · 예외 처리 `handleXxx`
- 테스트 메서드: 한국어 **명사형** + 밑줄 (예: `등록_시_로그인_사용자_저장과_목록_조회`)

### 그 외
- URL: kebab-case 복수 명사 (`/purchase-requests`), 경로 변수 camelCase (`{prNo}`)
- 상수: UPPER_SNAKE, `MAX`·`MIN`은 뒤에 (`PR_NAME_MAX`, `REMARK_BYTES_MAX`)
- 테이블 snake_case 단수형. 컬럼 접미어 `_id`·`_code`·`_no`·`_yn`·`_date`(일자)·`_at`(시각). 필드는 Y/N이면 `Yn`, 부분일치 검색값이면 `Like` 접미어
- Flyway: `V<n>__snake_case.sql`, 반복 실행은 `R__xxx.sql`

## API 규칙
- context-path `/api` (컨트롤러 매핑에는 `/api`를 붙이지 않음)
- 오류 응답은 항상 `{ "message": "..." }` → 서비스에서 `throw ApiException.badRequest/notFound/forbidden/conflict(...)`. 메시지는 화면에 그대로 보이는 한국어 문장
- 형식 검증(필수·패턴)은 요청 record + `@Valid`, 업무 규칙 검증은 서비스. 프론트가 검증해도 서버는 반드시 다시 검증
- 로그인 사용자는 컨트롤러 파라미터 `@CurrentUser LoginUser user` (요청 본문의 사용자 값은 믿지 않음)
- 날짜 응답은 `'YYYY-MM-DD'`, 값이 없으면 `''` (프론트 타입이 string). 금액·수량은 `BigDecimal`
- "오늘"은 `LocalDate.now(clock)` (Asia/Seoul). `LocalDate.now()` 직접 호출 금지
- 공통코드 컬럼에는 코드값만 저장, 코드명 변환은 화면에서

## API 문서 규칙 (springdoc, 상세: `common/config/OpenApiConfig.java` 상단)
- 컨트롤러 `@Tag`(한국어 그룹명), 메서드 `@Operation(summary)`, 경로·쿼리 파라미터 `@Parameter`, record 필드 `@Schema(description, example)`. `@Tag`·`summary`가 빠지면 `OpenApiDocsTest` 실패
- 공통코드 필드는 설명에 그룹을 적는다 (예: `구매요청상태 (공통코드 PR_STATUS)`). 날짜는 `YYYY-MM-DD`와 빈 값 여부
- 서비스에서 검증하는 필수값·길이는 `@Schema(requiredMode = REQUIRED, maxLength ...)`로 직접 표시 (`@NotBlank` 등은 자동)
- 정상 외 응답은 `@ApiResponse(responseCode, description)`만 쓴다 (본문 `{ message }`, 토큰 필요 API의 401은 자동). **`@ApiResponse`를 쓰면 성공 응답(200/204)도 반드시 함께** — 빠뜨리면 `OpenApiDocsTest` 실패
- 토큰 없이 호출하는 공개 API는 `@SecurityRequirements` (값 없이)
- operationId(프론트 코드 생성 시 함수·훅 이름)는 자동으로 `<도메인><메서드명>` (예: `purchaseRequestSearch`, 메서드명에 도메인이 있으면 그대로 `findCodes`). 직접 지정은 `@Operation(operationId)`, 중복이면 `OpenApiDocsTest` 실패
- 응답에만 쓰는 record의 필드는 자동으로 필수(required) 표시. **JSON에서 빠질 수 있는 필드**(`@JsonInclude(NON_NULL)`인데 null)만 `@Schema(requiredMode = NOT_REQUIRED)` (예: `LoginResponse`, `MenuNode`)

## MyBatis / DB 규칙
- SQL은 XML 매퍼에. 값은 `#{}`만 사용(`${}` 금지). 조회 결과는 record로 받으므로 SELECT에 record 필드를 모두 나열
- 컬럼 `snake_case` ↔ 필드 `camelCase` 자동 매핑. 부분 일치 검색어는 `SqlSearch.contains()`로 이스케이프
- 스키마 변경은 `db/migration`에 새 `V<n>__설명.sql` 추가. **이미 적용된 마이그레이션 파일은 수정 금지**
- 샘플데이터는 `db/sample/R__sample_data.sql`에서만 관리 (`ON CONFLICT DO NOTHING`으로 반복 실행 안전하게)

## 보안 (상세: `common/security/SecurityConfig.java` 상단)
- JWT 액세스 토큰(8시간, 갱신 토큰 없음). 비밀값(DB 비밀번호, `app.jwt.secret`)은 `application-local.yml` 또는 환경변수, 하드코딩 금지
- 로그인 2단계 인증 흐름은 `auth/AuthService.java` 상단. TOTP 검증은 서버에서만, 신뢰 기기 토큰은 SHA-256 해시로 저장
- 샘플 계정: 관리자 `admin / 1111`(구글 OTP), 일반현업 `user1 / 1111`

## 학습용 주석 규칙 (개발자가 Spring 입문자)
- 코드를 생성·수정할 때 Spring·라이브러리의 주요 문법·사용법을 한국어 주석으로 함께 작성
- 대상: 어노테이션(@RestController, @Transactional 등), DI, record, Spring Security, MyBatis XML 문법, Flyway, Jackson을 처음 쓰는 지점
- 같은 설명을 반복하지 말고 대표 파일을 참조 (예: `// 컨트롤러 작성법은 auth/AuthController.java 상단 참고`)
- 대표 파일: `ReactStartApplication`(DI), `AuthController`(MVC·API 문서 어노테이션), `LoginRequest`(@Schema), `OpenApiConfig`(springdoc), `AuthService`(@Transactional), `AuthMapper` + `AuthMapper.xml`(MyBatis), `CodeMapper.xml`(동적 SQL), `PurchaseRequestMapper.xml`(include·foreach), `SecurityConfig`(보안), `V1__init_schema.sql`(Flyway)
