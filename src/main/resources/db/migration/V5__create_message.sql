-- =====================================================================
-- V5: 메시지관리 (시스템관리 > 기본정보관리 > 메시지관리)
-- - message: 화면·서버에서 쓰는 다국어 메시지. 서버는 메모리 캐시로 읽는다 (system/message/MessageCache.java)
-- - 공통코드 LANGUAGE(언어), 메뉴 system.basic.message 추가
-- 샘플 메시지(COM0001 ~)는 db/sample/R__sample_data.sql
-- =====================================================================

CREATE TABLE message (
    -- [IDENTITY] 행을 넣을 때마다 PostgreSQL이 1, 2, 3 ... 일련번호를 자동으로 채운다 (INSERT에 이 컬럼을 적지 않는다)
    --   ALWAYS: 값을 직접 넣으면 오류 → 번호는 항상 DB가 정한다 (내부 시퀀스 사용, 채번 테이블 불필요)
    message_id      BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_code    VARCHAR(255) NOT NULL,              -- 메시지그룹(영문 대문자 3자리) + 일련번호 4자리. 예) COM0001
    message_lang    VARCHAR(20)  NOT NULL,              -- 공통코드 LANGUAGE
    message_content VARCHAR(255) NOT NULL,              -- {0}, {1} ... 자리에 실행 시 값을 넣는다
    use_yn          VARCHAR(1)   NOT NULL DEFAULT 'Y',  -- N이면 캐시(화면·서버 메시지)에서 빠진다
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      VARCHAR(50)  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by      VARCHAR(50)  NOT NULL
);
-- 같은 메시지 코드는 언어별로 하나만 (UNIQUE INDEX: 같은 값 조합을 두 번 넣으면 DB가 오류를 낸다)
CREATE UNIQUE INDEX ix_message_code_lang ON message (message_code, message_lang);
COMMENT ON TABLE message IS '다국어 메시지';

-- 공통코드: 언어
INSERT INTO code_group (group_code, group_name) VALUES ('LANGUAGE', '언어');
INSERT INTO code (group_code, code, code_name, sort_order, use_yn) VALUES
    ('LANGUAGE', 'ko', '한국어', 1, 'Y'),
    ('LANGUAGE', 'en', 'English', 2, 'Y');

-- 메뉴: 시스템관리 > 기본정보관리 > 메시지관리 (관리자 전용)
INSERT INTO menu (menu_id, parent_id, menu_name, path, sort_order, admin_only) VALUES
    ('system.basic.message', 'system.basic', '메시지관리', '/system/basic/message', 10, TRUE);
