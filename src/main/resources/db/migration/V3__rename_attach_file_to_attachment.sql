-- =====================================================================
-- V3: 첨부파일 테이블 이름 변경 attach_file → attachment (자바 record Attachment와 이름을 맞춘다)
--
-- 이미 적용된 V1은 고치지 않고 "바꾸는 SQL"을 새 버전으로 추가한다 (Flyway 규칙은 V1__init_schema.sql 상단 참고).
--
-- [ALTER TABLE … RENAME TO] 데이터·컬럼·코멘트·권한은 그대로 두고 이름만 바꾼다.
--   PK 제약조건과 인덱스 이름은 자동으로 바뀌지 않으므로 규칙(<테이블>_pkey, ix_<테이블>_…)에 맞게 함께 바꾼다.
--   (PK 제약조건 이름을 바꾸면 PK가 쓰는 인덱스 이름도 같이 바뀐다)
-- =====================================================================
ALTER TABLE attach_file RENAME TO attachment;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_pkey TO attachment_pkey;
ALTER INDEX ix_attach_file_ref RENAME TO ix_attachment_ref;
