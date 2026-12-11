## [백엔드] <시스템관리> > <기본정보관리> <메시지관리>

### 1. 개요
- 메뉴 경로: 시스템관리 > 기본정보관리 > 메시지관리  / 프론트 경로: features/system/massage
- 한 줄 설명
  - 사용자 메세지를 다국어로 DB로 관리.
  - 매번 DB를 읽지 않도록 Cache 적용.
  - 메시지가 추가,수정되었을 경우 Cache를 갱신.
  - 메세지는 {0},{1},{2}와 같이 사용될 수 있습니다.
- 참고할 기존 모듈: purchase.request 와 같은 구조

### 2. 테이블
- 신규: message
- 컬럼: 
  - 이름 | 타입 | 필수 | 설명(공통코드면 그룹명)
  - message_id | bigint | Y | 메시지 ID
  - message_code | varchar(255) | Y | 메시지 코드
  - message_lang | varchar(20) | Y | 메시지 언어(공통코드:LANGUAGE)
  - message_content | varchar(255) | Y | 메시지 내용
  - use_yn | varchar(1) | Y | 사용여부(Y/N)
  - created_at | timestamp | Y | 메시지 생성일시
  - created_by | varchar(20) | Y | 메시지 생성자
  - updated_at | timestamp | Y | 메시지 수정일시
- 메시지ID 채번: 일련번호
- 메세지코드 : 사용자 입력. 메시지그룹+일련번호 (예:COM0001)
- PK : message_id
- 유니크 인덱스 : message_code, message_lang

### 3. API 목록
| 메서드 | URL | 설명 |
| 메시지 목록 조회 |searchMessages|검색조건에 맞는 메시지 목록 조회 (검색조건: 메시지 내용(부분 일치), 메시지코드(부분 일치))|
| 메시지 등록 | registerMessage|메시지 등록, 그리드에서 입력한 복수 행의 신규 메세지 정보를 등록|
| 메시지 수정 | updateMessage|메시지 수정, 그리드에서 입력한 복수 행의 수정 메세지 정보를 수정|
| 메시지 캐쉬 갱신 | refreshMessageCache|메시지 캐쉬 갱신|

### 4. 요청·응답 필드
- 검색조건: 메시지 내용(부분 일치), 메시지코드(부분 일치)
- 목록 컬럼: 칼럼 전체
- 상세/저장 필드: message_code, message_lang, message_content, use_yn

### 5. 업무 규칙 (가장 중요)
- 필수값: message_code, message_lang, message_content, use_yn
- 권한: 시스템 관리자만
- 오류 메시지
  - 메세지 코드 + 메세지 언어 가 중복 : 메시지 코드와 언어가 중복되었습니다.

### 6. 샘플데이터 / 테스트
- 샘플데이터 생성
  - 데이터 처리와 관련된 기본 메세지들
    - 메세지 코드는 COM+일련번호4자리
    - 예시: 저장되었습니다. 수정되었습니다. 등록되었습니다. 요청을 실패하였습니다. {0}는 필수값입니다. 등등

### 7. 범위 밖 (이번에 안 하는 것)
-