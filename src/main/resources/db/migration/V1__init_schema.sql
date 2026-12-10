-- =====================================================================
-- V1: 초기 테이블 생성
--
-- [Flyway 규칙]
-- - 파일명 V<버전>__<설명>.sql 순서대로 한 번만 실행되고, 실행 이력은 flyway_schema_history 테이블에 남는다.
-- - 이미 실행된 파일은 절대 수정하지 않는다 (체크섬이 달라져 서버가 뜨지 않음). 변경은 V3__... 새 파일로 추가.
-- - 운영에도 반영되는 스키마·기준데이터는 db/migration, 로컬 샘플데이터는 db/sample (application-local.yml).
--
-- [공통 규칙]
-- - 코드 컬럼(상태·구분 등)에는 공통코드(code.code) 값을 저장하고 화면에서 코드명으로 표시한다.
-- - 화면이 빈 문자열('')로 다루는 문자 컬럼은 NOT NULL DEFAULT '' 로 두어 null 처리를 줄인다.
-- =====================================================================

-- 사용자 ----------------------------------------------------------------
CREATE TABLE app_user (
    user_id     VARCHAR(50)  PRIMARY KEY,
    password    VARCHAR(100) NOT NULL,                 -- 해시값 ({bcrypt}...). 평문 저장 금지
    user_name   VARCHAR(100) NOT NULL,
    role        VARCHAR(20)  NOT NULL,                 -- ADMIN / USER
    dept_name   VARCHAR(100) NOT NULL DEFAULT '',
    otp_enabled BOOLEAN      NOT NULL DEFAULT FALSE,   -- 구글 OTP 2차 인증 사용 여부
    use_yn      CHAR(1)      NOT NULL DEFAULT 'Y',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
COMMENT ON TABLE app_user IS '사용자';

-- 사용자별 OTP 등록 정보 (흐름은 auth/AuthService.java 상단 참고)
CREATE TABLE user_otp (
    user_id        VARCHAR(50) PRIMARY KEY REFERENCES app_user (user_id),
    secret         VARCHAR(64),                        -- 등록 완료된 비밀키 (Base32). null = 미등록
    last_step      BIGINT      NOT NULL DEFAULT -1,    -- 마지막으로 사용한 30초 단위 step (같은 코드 재사용 방지)
    pending_secret VARCHAR(64),                        -- 등록 대기 중 비밀키 (QR은 보여 줬지만 6자리 확인 전)
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
COMMENT ON TABLE user_otp IS '사용자 OTP 등록 정보';

-- 진행 중인 OTP 2차 인증 (비밀번호 통과 후 6자리 입력 대기, 5분)
CREATE TABLE otp_challenge (
    otp_token    VARCHAR(64) PRIMARY KEY,
    user_id      VARCHAR(50) NOT NULL REFERENCES app_user (user_id),
    setup_secret VARCHAR(64),                          -- 등록 중이면 그 비밀키, 이미 등록된 사용자면 null
    attempts     INT         NOT NULL DEFAULT 0,       -- 틀린 횟수
    expires_at   TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE otp_challenge IS 'OTP 2차 인증 진행 상태';

-- 신뢰 기기 ("30일간 OTP 생략"). 토큰 원문은 저장하지 않고 SHA-256 해시만 저장
CREATE TABLE trusted_device (
    token_hash VARCHAR(64) PRIMARY KEY,
    user_id    VARCHAR(50) NOT NULL REFERENCES app_user (user_id),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_trusted_device_user ON trusted_device (user_id);
COMMENT ON TABLE trusted_device IS 'OTP 생략 신뢰 기기';

-- 메뉴 ------------------------------------------------------------------
-- 3단계 트리(대메뉴 > 그룹 > 화면). path가 있는 행이 화면(말단) 메뉴
CREATE TABLE menu (
    menu_id    VARCHAR(100) PRIMARY KEY,               -- 예) purchase.request.register
    parent_id  VARCHAR(100) REFERENCES menu (menu_id),
    menu_name  VARCHAR(100) NOT NULL,
    path       VARCHAR(200),                           -- 예) /purchase/request/register
    sort_order INT          NOT NULL DEFAULT 0,
    admin_only BOOLEAN      NOT NULL DEFAULT FALSE,    -- true면 관리자만 (하위 메뉴 포함)
    use_yn     CHAR(1)      NOT NULL DEFAULT 'Y'
);
CREATE INDEX ix_menu_parent ON menu (parent_id);
COMMENT ON TABLE menu IS '메뉴';

CREATE TABLE favorite_menu (
    user_id    VARCHAR(50)  NOT NULL REFERENCES app_user (user_id),
    menu_id    VARCHAR(100) NOT NULL REFERENCES menu (menu_id),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, menu_id)
);
COMMENT ON TABLE favorite_menu IS '사용자 즐겨찾기 메뉴';

-- 공통코드 --------------------------------------------------------------
CREATE TABLE code_group (
    group_code VARCHAR(50)  PRIMARY KEY,
    group_name VARCHAR(100) NOT NULL,
    use_yn     CHAR(1)      NOT NULL DEFAULT 'Y'
);
COMMENT ON TABLE code_group IS '공통코드 그룹';

CREATE TABLE code (
    group_code VARCHAR(50)  NOT NULL REFERENCES code_group (group_code),
    code       VARCHAR(50)  NOT NULL,
    code_name  VARCHAR(100) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    use_yn     CHAR(1)      NOT NULL DEFAULT 'Y',      -- N: 새로 선택할 수 없지만 기존 데이터 표시에는 사용
    PRIMARY KEY (group_code, code)
);
COMMENT ON TABLE code IS '공통코드';

-- 그리드 개인화 (사용자별 열 너비·순서·숨김) ------------------------------
CREATE TABLE grid_setting (
    user_id    VARCHAR(50)  NOT NULL REFERENCES app_user (user_id),
    grid_id    VARCHAR(200) NOT NULL,                  -- '<menuId>.<그리드 이름>' (화면 코드에서 고정)
    layout     JSONB        NOT NULL,                  -- GridLayoutSetting[] (프론트 shared/grid/gridLayout.ts)
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, grid_id)
);
COMMENT ON TABLE grid_setting IS '그리드 개인화 설정';

-- 품목 마스터 -----------------------------------------------------------
CREATE TABLE item (
    item_code      VARCHAR(30)    PRIMARY KEY,
    item_name      VARCHAR(200)   NOT NULL,
    spec           VARCHAR(200)   NOT NULL DEFAULT '',
    item_type      VARCHAR(20)    NOT NULL,            -- 공통코드 ITEM_TYPE
    req_unit       VARCHAR(20)    NOT NULL,            -- 신청단위
    order_unit     VARCHAR(20)    NOT NULL,            -- 발주단위
    min_order_qty  NUMERIC(15, 3) NOT NULL DEFAULT 0,  -- 최소발주수량
    order_conv_qty NUMERIC(15, 3) NOT NULL DEFAULT 1,  -- 발주환산수량 (신청단위 1개 = 발주단위 몇 개)
    use_yn         CHAR(1)        NOT NULL DEFAULT 'Y'
);
COMMENT ON TABLE item IS '품목 마스터';

-- 구매요청 --------------------------------------------------------------
CREATE TABLE purchase_request (
    pr_no           VARCHAR(20)    PRIMARY KEY,        -- PR + YYYYMM + 월별 일련번호 4자리
    pr_status       VARCHAR(20)    NOT NULL,           -- 공통코드 PR_STATUS
    company         VARCHAR(20)    NOT NULL,           -- 공통코드 COMPANY
    pr_name         VARCHAR(200)   NOT NULL,
    item_type       VARCHAR(20)    NOT NULL,           -- 공통코드 ITEM_TYPE
    contract_type   VARCHAR(20)    NOT NULL,           -- 공통코드 CONTRACT_TYPE
    req_type        VARCHAR(20)    NOT NULL,           -- 공통코드 REQ_TYPE
    in_out          VARCHAR(20)    NOT NULL,           -- 공통코드 IN_OUT
    currency        VARCHAR(10)    NOT NULL,           -- 공통코드 CURRENCY
    budget          NUMERIC(18, 2) NOT NULL DEFAULT 0,
    due_date        DATE           NOT NULL,           -- 납품기한
    contract_start  DATE,                              -- 계약기간 (단가계약만)
    contract_end    DATE,
    requester_id    VARCHAR(50)    NOT NULL,           -- 구매요청자 ID (본인 수정 확인용)
    requester_name  VARCHAR(100)   NOT NULL,           -- 요청 당시 이름·부서 (이후 인사이동과 무관하게 유지)
    req_dept        VARCHAR(100)   NOT NULL DEFAULT '',
    req_date        DATE           NOT NULL,           -- 구매요청일자 (등록·수정 시점)
    buyer           VARCHAR(100)   NOT NULL DEFAULT '', -- 구매담당자 (접수 후)
    receipt_date    DATE,                              -- 접수일자
    approval_status VARCHAR(20)    NOT NULL DEFAULT 'NONE', -- 공통코드 APPROVAL_STATUS
    approval_no     VARCHAR(30)    NOT NULL DEFAULT '',
    remark          VARCHAR(1000)  NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    created_by      VARCHAR(50)    NOT NULL,
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_by      VARCHAR(50)    NOT NULL
);
CREATE INDEX ix_purchase_request_req_date ON purchase_request (req_date);
COMMENT ON TABLE purchase_request IS '구매요청';

CREATE TABLE purchase_request_item (
    pr_no           VARCHAR(20)    NOT NULL REFERENCES purchase_request (pr_no),
    seq             INT            NOT NULL,           -- 순번 (1부터)
    progress_status VARCHAR(50)    NOT NULL DEFAULT '', -- 구매진행상태 (표시용 이름)
    item_code       VARCHAR(30)    NOT NULL,
    item_name       VARCHAR(200)   NOT NULL,
    spec            VARCHAR(200)   NOT NULL DEFAULT '',
    req_unit        VARCHAR(20)    NOT NULL DEFAULT '',
    order_unit      VARCHAR(20)    NOT NULL DEFAULT '',
    min_order_qty   NUMERIC(15, 3) NOT NULL DEFAULT 0,
    order_conv_qty  NUMERIC(15, 3) NOT NULL DEFAULT 1,
    qty             NUMERIC(15, 3) NOT NULL,           -- 요청수량
    delivery_place  VARCHAR(200)   NOT NULL DEFAULT '',
    model           VARCHAR(100)   NOT NULL DEFAULT '',
    remark          VARCHAR(500)   NOT NULL DEFAULT '',
    PRIMARY KEY (pr_no, seq)
);
COMMENT ON TABLE purchase_request_item IS '구매요청 품목';

-- 첨부파일 (업무 공통. ref_type + ref_id 로 어느 문서의 파일인지 구분) ----
CREATE TABLE attach_file (
    file_id    VARCHAR(50)  PRIMARY KEY,
    ref_type   VARCHAR(30)  NOT NULL,                  -- 예) PURCHASE_REQUEST
    ref_id     VARCHAR(50)  NOT NULL,                  -- 예) 구매요청번호
    file_name  VARCHAR(255) NOT NULL,
    file_size  BIGINT       NOT NULL DEFAULT 0,        -- byte
    sort_order INT          NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_attach_file_ref ON attach_file (ref_type, ref_id);
COMMENT ON TABLE attach_file IS '첨부파일';

-- 문서번호 채번 (문서종류·년월별 마지막 일련번호) -------------------------
CREATE TABLE doc_no_seq (
    doc_type VARCHAR(10) NOT NULL,                     -- 예) PR
    yyyymm   CHAR(6)     NOT NULL,
    last_seq INT         NOT NULL,
    PRIMARY KEY (doc_type, yyyymm)
);
COMMENT ON TABLE doc_no_seq IS '문서번호 채번';
