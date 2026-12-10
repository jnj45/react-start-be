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

## API 목록
| 메서드 | 경로 (/api 뒤) | 설명 |
|---|---|---|
| POST | /auth/login, /auth/otp/verify | 로그인, OTP 2차 인증 (공개) |
| GET / POST | /auth/me, /auth/logout | 현재 사용자, 로그아웃 |
| GET | /menus | 권한별 메뉴 트리 |
| GET / PUT / DELETE | /favorites, /favorites/{menuId} | 즐겨찾기 |
| GET | /codes/{groupCode}?useYn=Y | 공통코드 |
| GET / PUT / DELETE | /grid-settings/{gridId} | 그리드 개인화 |
| GET | /items?itemCode=&itemName= | 품목검색 |
| GET / POST / PUT | /purchase-requests[/{prNo}[/items]] | 구매요청 목록·상세·품목·등록·수정 |

## DB 초기화 (샘플데이터 처음 상태로)
샘플 구매요청의 요청일자는 처음 실행한 날 기준이다. 다시 만들려면 스키마를 비우고 서버를 재시작한다.
```sql
-- psql: docker exec -it postgres psql -U postgres -d react-start
DROP SCHEMA public CASCADE; CREATE SCHEMA public;
```
OTP 등록만 처음부터 다시 하려면: `DELETE FROM trusted_device; DELETE FROM user_otp WHERE user_id = 'admin';`

## 구조·규칙
`CLAUDE.md` 참고
