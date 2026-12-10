# CLAUDE.md

사내 B2B 업무 시스템 React 프론트(`../react-start`)의 백엔드 API 서버 (Spring Boot).
API 경로·요청·응답 형식은 프론트 `src/mocks/handlers/*.ts`(MSW)와 `features/**/types.ts`가 기준이다.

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
| 테스트 | JUnit 5, AssertJ, MockMvc |
- 의존성 추가는 `build.gradle`에. Spring 계열은 버전을 적지 않음(BOM). 그 외는 정확한 버전 고정
- Spring Boot 버전을 올릴 때는 MyBatis 스타터 호환 버전을 함께 확인

## 패키지 구조 (`com.reactstart`)
```
common/     error(ApiException, 전역 예외 처리) · security(SecurityConfig, JWT, @CurrentUser)
            config(WebConfig, Clock) · sql(SqlSearch) · file(첨부파일) · docno(문서번호 채번)
auth/       로그인·OTP (Totp, AuthService)
menu/ code/ grid/        메뉴·즐겨찾기 / 공통코드 / 그리드 개인화
master/item/             품목 마스터
purchase/request/        구매요청 (업무 모듈 예시)
resources/
  mapper/<모듈 경로>/XxxMapper.xml    MyBatis SQL
  db/migration/V*__*.sql             스키마·기준데이터 (모든 환경)
  db/sample/R__sample_data.sql       로컬 샘플데이터 (local 프로필만)
```

### 업무 모듈 규칙
- 패키지는 프론트 `features/<대메뉴>/<중메뉴>`와 같은 경로 (예: `purchase.request`). 영문 소문자
- 파일: `XxxController` → `XxxService` → `XxxMapper`(+ `resources/mapper/.../XxxMapper.xml`). 클래스명은 도메인 접두어로 앱 전체 고유
- 요청·응답·조회 결과 타입은 **record**. 필드명은 프론트 타입과 동일(JSON 그대로 매핑)
- 컨트롤러: 요청 받아 서비스 호출만. 서비스: 업무 규칙·검증·`@Transactional`. 매퍼: SQL만
- **새 API 추가** = 컨트롤러·서비스·매퍼·XML 작성 → 프론트 MSW 핸들러와 같은 경로·형식인지 확인. `SecurityConfig`는 공개 API일 때만 수정

## API 규칙
- context-path `/api` (컨트롤러 매핑에는 `/api`를 붙이지 않음)
- 오류 응답은 항상 `{ "message": "..." }` → 서비스에서 `throw ApiException.badRequest/notFound/forbidden/conflict(...)`. 메시지는 화면에 그대로 보이는 한국어 문장
- 형식 검증(필수·패턴)은 요청 record + `@Valid`, 업무 규칙 검증은 서비스. 프론트가 검증해도 서버는 반드시 다시 검증
- 로그인 사용자는 컨트롤러 파라미터 `@CurrentUser LoginUser user` (요청 본문의 사용자 값은 믿지 않음)
- 날짜 응답은 `'YYYY-MM-DD'`, 값이 없으면 `''` (프론트 타입이 string). 금액·수량은 `BigDecimal`
- "오늘"은 `LocalDate.now(clock)` (Asia/Seoul). `LocalDate.now()` 직접 호출 금지
- 공통코드 컬럼에는 코드값만 저장, 코드명 변환은 화면에서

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
- 대표 파일: `ReactStartApplication`(DI), `AuthController`(MVC), `AuthService`(@Transactional), `AuthMapper` + `AuthMapper.xml`(MyBatis), `CodeMapper.xml`(동적 SQL), `PurchaseRequestMapper.xml`(include·foreach), `SecurityConfig`(보안), `V1__init_schema.sql`(Flyway)
