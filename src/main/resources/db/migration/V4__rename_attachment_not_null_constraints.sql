-- =====================================================================
-- V4: attachment 테이블의 NOT NULL 제약조건 이름 정리 (V3에서 테이블 이름만 바뀌고 남은 옛 이름)
--
-- [PostgreSQL 18] NOT NULL도 이름 있는 제약조건(<테이블>_<컬럼>_not_null)으로 저장된다.
--   이름은 테이블을 만들 때 정해지고 RENAME TO로 테이블 이름을 바꿔도 따라 바뀌지 않으므로 직접 바꾼다.
--   현재 이름 확인: SELECT conname FROM pg_constraint WHERE conrelid = 'attachment'::regclass;
-- =====================================================================
ALTER TABLE attachment RENAME CONSTRAINT attach_file_file_id_not_null    TO attachment_file_id_not_null;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_ref_type_not_null   TO attachment_ref_type_not_null;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_ref_id_not_null     TO attachment_ref_id_not_null;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_file_name_not_null  TO attachment_file_name_not_null;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_file_size_not_null  TO attachment_file_size_not_null;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_sort_order_not_null TO attachment_sort_order_not_null;
ALTER TABLE attachment RENAME CONSTRAINT attach_file_created_at_not_null TO attachment_created_at_not_null;
