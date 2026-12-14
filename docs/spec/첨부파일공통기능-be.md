## [백엔드] 첩부파일 업로드/다운로드 공통기능

### 1. 개요
- 첨부파일을 업로드 및 다운로드하는 공통 기능입니다.

### 2. 테이블
- 기존: attachment 테이블 변경 필요
- 컬럼: 
  - 이름 | 타입 | 필수 | 설명(공통코드면 그룹명)
  - attach_id | varchar(255) | Y | 첨부파일 ID
  - attach_seq | number(2) | Y | 첨부파일 순번
  - org_file_name | varchar(255) | Y | 원 첨부파일명(사용자의 파일명)
  - svr_file_name | varchar(255) | Y | 서버 파일명
  - svr_file_path | varchar(500) | Y | 서버 파일경로
  - file_size | number(10) | Y | 파일 크기(byte)
  - use_yn | varchar(1) | Y | 사용여부(Y/N)
  - created_at | timestamptz | Y | 생성일시
  - created_by | varchar(50) | Y | 생성자
  - updated_at | timestamptz | Y | 수정일시
  - updated_by | varchar(50) | Y | 수정자
- PK : attach_id, attach_seq
- 기존 ref_type, ref_id 칼럼 필요없음.
- 기존 sort_order는 attach_seq로 변경

### 3. API 목록
| 메서드 | URL | 설명 |
| 파일업로드 | uploadFiles | 복수의 파일을 신규 또는 추가 업로드 처리 |
| 파일업로드 | deleteFiles | 복수의 파일을 삭제처리 |
| 파일다운로드 | downloadFiles | 단일파일 다운로드 또는 첨부파일ID의 전체 다운로드 시에는 압축해서 다운로드 |

### 4. 요청·응답 필드

### 5. 업무 규칙 (가장 중요)
- 첨부파일 ID: UUID 채번
- 첨부파일 순번 : 하나의 첨부파일ID에 여러 개의 첨부파일 있음.
- svr_file_name : 서버에 저장할 때는 "UUID+일련번호(2자리).확장자" 로 저장.
- svr_file_path : 첨부파일 base 디렉토리(프로퍼티 파일에서 관리)이하 경로만 저장.
  - 업로드한 일자의 YYYYMM 디텍토리로 생성하여 저장.
- use_yn : 업로드 파일을 삭제하는 경우 실제 파일을 지우지 않고 사용여부를 N으로 변경.
- 파일당 용량 초과 여부 검사 : 프로퍼티에서 관리. 초과 시 사용자에 메세지 출력
- 전체 파일 용량 초과 여부 검사 : 프로퍼티에서 관리. 초과 시 사용자에 메세지 출력
- 클라우드 서버 저장 방식으로 전환도 고려하여 최소한의 변경으로 전환할 수 있도록 구현
- 첨부파일 base 디렉토리 (~/attachment)

### 6. 샘플데이터 / 테스트

### 7. 범위 밖 (이번에 안 하는 것)