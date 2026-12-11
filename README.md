# react-start-be

React 프론트(`react-start`)용 백엔드 API 서버 — Spring Boot 4.2 / Java 25 / Spring Security(JWT) / MyBatis / PostgreSQL

## 처음 실행
1. 도커 PostgreSQL에 `react-start` 데이터베이스가 있어야 한다 (테이블은 서버가 시작할 때 Flyway가 만든다)
2. `src/main/resources/application-local.yml`의 DB 비밀번호 확인 (없으면 `application-local.yml.example`을 복사해서 작성)
3. 실행
   - IntelliJ: `ReactStartApplication` 실행 (▶)
   - 터미널: `./gradlew bootRun` (Windows PowerShell: `.\gradlew bootRun`)
4. 확인: http://localhost:8080/api/actuator/health → `{"status":"UP"}`

## 프론트와 연결
프론트 `react-start`에서
1. `.env.development`의 `VITE_USE_MOCK=false` (MSW 끄기)
2. `vite.config.ts`에 개발 서버 프록시 추가 (브라우저는 같은 주소로 요청 → CORS 설정 불필요)
   ```ts
   server: { proxy: { '/api': 'http://localhost:8080' } },
   ```

## API 문서 (API 명세의 기준)
서버를 실행한 뒤
- **Swagger UI**: http://localhost:8080/api/swagger-ui.html — API 목록·요청/응답 필드 설명, *Try it out*으로 바로 호출
  1. `인증 › POST /auth/login`을 `{"userId":"user1","password":"1111"}`로 실행
  2. 응답의 `accessToken`을 오른쪽 위 **Authorize**에 붙여넣기 → 다른 API 호출
- **OpenAPI 명세 JSON**: http://localhost:8080/api/v3/api-docs — 프론트 타입·호출 코드 생성 도구(orval 등)의 입력
- 운영(`prod` 프로필)에서는 문서가 꺼진다 (`application-prod.yml`)

## DB 초기화 (샘플데이터 처음 상태로)
샘플 구매요청의 요청일자는 처음 실행한 날 기준이다. 다시 만들려면 스키마를 비우고 서버를 재시작한다.
```sql
-- psql: docker exec -it postgres psql -U postgres -d react-start
DROP SCHEMA public CASCADE; CREATE SCHEMA public;
```
OTP 등록만 처음부터 다시 하려면: `DELETE FROM trusted_device; DELETE FROM user_otp WHERE user_id = 'admin';`

## 구조·규칙
`CLAUDE.md` 참고
