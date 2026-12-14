-- =====================================================================
-- V6: 첨부파일 공통기능 (docs/spec/첨부파일공통기능-be.md)
--
-- 1. attachment 테이블을 "첨부파일 ID(UUID) + 순번" 구조로 다시 만든다
--    - 업무 문서는 ref_type/ref_id 대신 자기 테이블의 attach_id 컬럼으로 첨부파일 묶음을 가리킨다
--    - 기존 행은 목록 표시용 샘플뿐이고(실제 파일 없음) 컬럼 구성이 모두 바뀌므로 지우고 새로 만든다
--      (샘플 첨부파일은 db/sample/R__sample_data.sql 에서 다시 넣는다)
-- 2. purchase_request 에 attach_id 컬럼 추가
--
-- 파일 자체는 DB가 아니라 저장소(로컬 디스크: app.attachment.base-dir)에 둔다 → common/file/FileStorage.java
-- =====================================================================

DROP TABLE attachment;

CREATE TABLE attachment (
    attach_id     VARCHAR(255) NOT NULL,              -- 첨부파일 ID (UUID). 한 업무 문서의 파일 묶음
    -- [SMALLINT] 2바이트 정수. 명세의 number(2) → CHECK 제약으로 1~99만 허용 (어기면 DB 오류)
    attach_seq    SMALLINT     NOT NULL CHECK (attach_seq BETWEEN 1 AND 99), -- 순번 (삭제된 파일도 번호를 차지한다)
    org_file_name VARCHAR(255) NOT NULL,              -- 사용자가 올린 원래 파일명 (다운로드 시 이 이름으로 내려준다)
    svr_file_name VARCHAR(255) NOT NULL,              -- 저장 파일명: 첨부파일ID + 순번 2자리 + .확장자
    svr_file_path VARCHAR(500) NOT NULL,              -- 저장 경로: base 디렉토리 아래 경로만 (업로드 년월 YYYYMM)
    file_size     BIGINT       NOT NULL,              -- byte
    use_yn        VARCHAR(1)   NOT NULL DEFAULT 'Y',  -- 삭제하면 N (실제 파일은 지우지 않는다)
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    VARCHAR(50)  NOT NULL,              -- 사용자 ID (app_user.user_id와 같은 길이)
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by    VARCHAR(50)  NOT NULL,
    PRIMARY KEY (attach_id, attach_seq)
);
COMMENT ON TABLE attachment IS '첨부파일';

-- 구매요청의 첨부파일 묶음. 첨부파일이 없으면 '' (다른 문자 컬럼과 같이 NULL 대신 빈 값)
ALTER TABLE purchase_request ADD COLUMN attach_id VARCHAR(255) NOT NULL DEFAULT '';
