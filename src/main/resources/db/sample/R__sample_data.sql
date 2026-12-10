-- =====================================================================
-- 로컬 개발용 샘플데이터 (application-local.yml 에서만 실행. 운영 반영 금지)
-- 출처: 프론트 src/mocks/data/*.ts (users, favorites, items, purchaseRequests)
--
-- [Flyway 반복 마이그레이션 R__] 버전 마이그레이션(V*)이 모두 끝난 뒤 실행되고, 파일 내용이 바뀌면 다시 실행된다.
--   그래서 모든 INSERT는 ON CONFLICT DO NOTHING 으로 여러 번 실행해도 안전하게 작성한다.
-- 구매요청일자는 MSW 목과 같이 "처음 실행한 날" 기준으로 만든다 (15번 = 그날, 번호가 1 작을수록 5일 전).
-- 처음 상태로 되돌리려면 README.md의 "DB 초기화"를 참고한다.
-- =====================================================================

-- 샘플 계정 (비밀번호는 모두 1111, BCrypt 해시). admin: 구글 OTP 사용 / user1: 미사용
INSERT INTO app_user (user_id, password, user_name, role, dept_name, otp_enabled) VALUES
    ('admin', '{bcrypt}$2a$10$sTEQEdYMc0aKnuCDyE9Y9uHuRDtB8aVvhdCL22EnWCKLdA616eSXu', '관리자', 'ADMIN', '정보시스템팀', TRUE),
    ('user1', '{bcrypt}$2a$10$sTEQEdYMc0aKnuCDyE9Y9uHuRDtB8aVvhdCL22EnWCKLdA616eSXu', '홍길동', 'USER', '구매팀', FALSE)
ON CONFLICT (user_id) DO NOTHING;

-- 즐겨찾기 (created_at 순서 = 표시 순서)
INSERT INTO favorite_menu (user_id, menu_id, created_at) VALUES
    ('admin', 'system.basic.user', now() + interval '0 second'),
    ('admin', 'stats.by-manager', now() + interval '1 second')
ON CONFLICT DO NOTHING;

-- 품목 마스터
INSERT INTO item (item_code, item_name, spec, item_type, req_unit, order_unit, min_order_qty, order_conv_qty) VALUES
    ('001019', '종합 건축 공사', '연면적 1,200㎡', 'CONSTRUCTION', '식', '식', 1, 1),
    ('001044', '전기 설비 공사', '수변전 설비 증설', 'CONSTRUCTION', '식', '식', 1, 1),
    ('001052', '소방 설비 보강', '스프링클러 교체', 'CONSTRUCTION', '식', '식', 1, 1),
    ('001073', '방수 공사', '옥상 우레탄 방수', 'CONSTRUCTION', '㎡', '㎡', 100, 1),
    ('002031', 'A4 복사용지', '80g 2,500매/박스', 'GOODS', 'BOX', 'BOX', 5, 1),
    ('002118', '사무용 의자', '메쉬형', 'GOODS', 'EA', 'EA', 1, 1),
    ('002204', '레이저 프린터 토너', '검정 / 3,000매', 'GOODS', 'EA', 'EA', 2, 1),
    ('002310', '27인치 모니터', 'QHD / IPS', 'GOODS', 'EA', 'EA', 1, 1),
    ('002377', '사무용 책상', '1400x700', 'GOODS', 'EA', 'EA', 1, 1),
    ('002415', '볼펜', '0.5mm 흑색', 'GOODS', 'EA', 'BOX', 1, 12),
    ('003008', '시설 경비 용역', '24시간 2인 1조', 'SERVICE', '월', '월', 6, 1),
    ('003015', '청소 용역', '사무동 3개층', 'SERVICE', '월', '월', 6, 1),
    ('003027', '전산 유지보수', '서버 12식', 'SERVICE', '월', '월', 12, 1),
    ('004002', '업무용 노트북', '14인치 / 16GB', 'ASSET', 'EA', 'EA', 1, 1),
    ('004011', '지게차', '2.5톤 전동식', 'ASSET', '대', '대', 1, 1)
ON CONFLICT (item_code) DO NOTHING;

-- 구매요청 15건 (requester_id는 샘플 계정과 겹치지 않음 → 작성중 건도 user1이 수정할 수 없다)
INSERT INTO purchase_request (pr_no, pr_status, company, pr_name, item_type, contract_type, req_type, in_out, currency,
                              budget, due_date, contract_start, contract_end, requester_id, requester_name, req_dept,
                              req_date, buyer, receipt_date, approval_status, approval_no, remark, created_by, updated_by) VALUES
    ('PR2026120001', 'DRAFT', 'ECBANK', '본사 사무용 소모품 구매', 'GOODS', 'GENERAL', 'REGULAR', 'DOMESTIC', 'KRW',
     5000000, '2027-02-15', NULL, NULL, 'kimmj', '김민지', '총무팀',
     CURRENT_DATE - 70, '', NULL, 'NONE', '', '', 'kimmj', 'kimmj'),
    ('PR2026120002', 'REQUESTED', 'ECBANK', '신규 입사자 업무용 비품 구매', 'GOODS', 'GENERAL', 'URGENT', 'DOMESTIC', 'KRW',
     10000000, '2027-03-30', NULL, NULL, 'leedy', '이도윤', '인사팀',
     CURRENT_DATE - 65, '', NULL, 'IN_PROGRESS', 'AP202611000002', '', 'leedy', 'leedy'),
    ('PR2026120003', 'RECEIVED', 'ECBANK', '2027년 본사 시설 경비 용역', 'SERVICE', 'UNIT_PRICE', 'REGULAR', 'DOMESTIC', 'KRW',
     15000000, '2027-04-15', '2027-01-01', '2027-12-31', 'parksj', '박서준', '총무팀',
     CURRENT_DATE - 60, '양근호', CURRENT_DATE - 60 + 2, 'APPROVED', 'AP202611000003', '총무팀 요청 건입니다. 납품 일정은 담당자와 협의 바랍니다.', 'parksj', 'parksj'),
    ('PR2026120004', 'RECEIVED', 'ECTECH', '제2공장 전기 설비 증설 공사', 'CONSTRUCTION', 'GENERAL', 'REGULAR', 'DOMESTIC', 'KRW',
     20000000, '2027-05-30', NULL, NULL, 'choiyn', '최유나', '설비팀',
     CURRENT_DATE - 55, '양근호', CURRENT_DATE - 55 + 2, 'APPROVED', 'AP202611000004', '', 'choiyn', 'choiyn'),
    ('PR2026120005', 'REJECTED', 'ECBANK', '회의실 모니터 반품', 'GOODS', 'GENERAL', 'RETURN', 'FOREIGN', 'USD',
     125000, '2027-06-15', NULL, NULL, 'jeonghj', '정하준', 'IT운영팀',
     CURRENT_DATE - 50, '한지수', CURRENT_DATE - 50 + 2, 'REJECTED', 'AP202611000005', '', 'jeonghj', 'jeonghj'),
    ('PR2026120006', 'DONE', 'ECBANK', '사무용 가구 교체 (3층)', 'GOODS', 'GENERAL', 'REGULAR', 'DOMESTIC', 'KRW',
     30000000, '2027-01-30', NULL, NULL, 'kimmj', '김민지', '총무팀',
     CURRENT_DATE - 45, '한지수', CURRENT_DATE - 45 + 2, 'APPROVED', 'AP202611000006', '총무팀 요청 건입니다. 납품 일정은 담당자와 협의 바랍니다.', 'kimmj', 'kimmj'),
    ('PR2026120007', 'RECEIVED', 'ECBANK', '전산 장비 긴급 유지보수', 'SERVICE', 'UNIT_PRICE', 'URGENT', 'DOMESTIC', 'KRW',
     35000000, '2027-02-15', '2027-01-01', '2027-12-31', 'jeonghj', '정하준', 'IT운영팀',
     CURRENT_DATE - 40, '양근호', CURRENT_DATE - 40 + 2, 'APPROVED', 'AP202611000007', '', 'jeonghj', 'jeonghj'),
    ('PR2026120008', 'HOLD', 'ECTRADE', '물류센터 지게차 도입', 'ASSET', 'GENERAL', 'SPOT', 'DOMESTIC', 'KRW',
     40000000, '2027-03-30', NULL, NULL, 'ohsh', '오세훈', '물류팀',
     CURRENT_DATE - 35, '한지수', CURRENT_DATE - 35 + 2, 'APPROVED', 'AP202611000008', '', 'ohsh', 'ohsh'),
    ('PR2026120009', 'DRAFT', 'ECBANK', '본관 옥상 방수 공사', 'CONSTRUCTION', 'GENERAL', 'REGULAR', 'DOMESTIC', 'KRW',
     45000000, '2027-04-15', NULL, NULL, 'choiyn', '최유나', '설비팀',
     CURRENT_DATE - 30, '', NULL, 'RECALLED', 'AP202611000009', '설비팀 요청 건입니다. 납품 일정은 담당자와 협의 바랍니다.', 'choiyn', 'choiyn'),
    ('PR2026120010', 'REQUESTED', 'ECBANK', '사무동 청소 용역 (상반기)', 'SERVICE', 'UNIT_PRICE', 'REGULAR', 'FOREIGN', 'USD',
     250000, '2027-05-30', '2027-01-01', '2027-12-31', 'parksj', '박서준', '총무팀',
     CURRENT_DATE - 25, '', NULL, 'IN_PROGRESS', 'AP202611000010', '', 'parksj', 'parksj'),
    ('PR2026120011', 'RECEIVED', 'ECBANK', '프린터 토너 긴급 보충', 'GOODS', 'GENERAL', 'URGENT', 'DOMESTIC', 'KRW',
     55000000, '2027-06-15', NULL, NULL, 'yanggh', '양근호', 'PMO',
     CURRENT_DATE - 20, '양근호', CURRENT_DATE - 20 + 2, 'APPROVED', 'AP202611000011', '', 'yanggh', 'yanggh'),
    ('PR2026120012', 'DONE', 'ECTECH', '제1공장 소방 설비 보강 공사', 'CONSTRUCTION', 'GENERAL', 'REGULAR', 'DOMESTIC', 'KRW',
     60000000, '2027-01-30', NULL, NULL, 'yooncw', '윤채원', '안전환경팀',
     CURRENT_DATE - 15, '양근호', CURRENT_DATE - 15 + 2, 'APPROVED', 'AP202611000012', '안전환경팀 요청 건입니다. 납품 일정은 담당자와 협의 바랍니다.', 'yooncw', 'yooncw'),
    ('PR2026120013', 'RECEIVED', 'ECBANK', '영업팀 노트북 교체', 'ASSET', 'GENERAL', 'SPOT', 'DOMESTIC', 'KRW',
     65000000, '2027-02-15', NULL, NULL, 'seojh', '서지호', '영업기획팀',
     CURRENT_DATE - 10, '한지수', CURRENT_DATE - 10 + 2, 'APPROVED', 'AP202611000013', '', 'seojh', 'seojh'),
    ('PR2026120014', 'REJECTED', 'ECBANK', '임시 경비 인력 추가 투입', 'SERVICE', 'UNIT_PRICE', 'URGENT', 'DOMESTIC', 'KRW',
     70000000, '2027-03-30', '2027-01-01', '2027-12-31', 'leedy', '이도윤', '총무팀',
     CURRENT_DATE - 5, '한지수', CURRENT_DATE - 5 + 2, 'REJECTED', 'AP202611000014', '', 'leedy', 'leedy'),
    ('PR2026120015', 'RECEIVED', 'ECBANK', '[물품] OOOO사업장 소모품/비품 공급계약 -총무', 'GOODS', 'GENERAL', 'REGULAR', 'FOREIGN', 'USD',
     375000, '2027-04-15', NULL, NULL, 'yanggh', '양근호', 'PMO',
     CURRENT_DATE - 0, '양근호', CURRENT_DATE - 0 + 2, 'APPROVED', 'AP202611000015', 'PMO 요청 건입니다. 납품 일정은 담당자와 협의 바랍니다.', 'yanggh', 'yanggh')
ON CONFLICT (pr_no) DO NOTHING;

-- 구매요청 품목
INSERT INTO purchase_request_item (pr_no, seq, progress_status, item_code, item_name, spec, req_unit, order_unit,
                                   min_order_qty, order_conv_qty, qty, delivery_place, model, remark) VALUES
    ('PR2026120001', 1, '작성중', '002118', '사무용 의자', '메쉬형', 'EA', 'EA', 1, 1, 8, '본사 총무팀', 'CH-2200', ''),
    ('PR2026120001', 2, '작성중', '002204', '레이저 프린터 토너', '검정 / 3,000매', 'EA', 'EA', 2, 1, 11, '본사 총무팀', 'TN-3480', ''),
    ('PR2026120002', 1, '구매요청', '002204', '레이저 프린터 토너', '검정 / 3,000매', 'EA', 'EA', 2, 1, 15, '본사 인사팀', 'TN-3480', '긴급 납품 요망'),
    ('PR2026120002', 2, '구매요청', '002310', '27인치 모니터', 'QHD / IPS', 'EA', 'EA', 1, 1, 18, '본사 인사팀', 'MN-27Q5', ''),
    ('PR2026120002', 3, '구매요청', '002377', '사무용 책상', '1400x700', 'EA', 'EA', 1, 1, 1, '본사 인사팀', 'DK-1407', ''),
    ('PR2026120003', 1, '구매요청접수', '003008', '시설 경비 용역', '24시간 2인 1조', '월', '월', 6, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120003', 2, '구매요청접수', '003015', '청소 용역', '사무동 3개층', '월', '월', 6, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120003', 3, '구매요청접수', '003027', '전산 유지보수', '서버 12식', '월', '월', 12, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120004', 1, '구매요청접수', '001019', '종합 건축 공사', '연면적 1,200㎡', '식', '식', 1, 1, 1, '본사 설비팀', '', ''),
    ('PR2026120005', 1, '반려', '002415', '볼펜', '0.5mm 흑색', 'EA', 'BOX', 1, 12, 16, '본사 IT운영팀', '', ''),
    ('PR2026120005', 2, '반려', '002031', 'A4 복사용지', '80g 2,500매/박스', 'BOX', 'BOX', 5, 1, 19, '본사 IT운영팀', '', ''),
    ('PR2026120006', 1, '발주완료', '002031', 'A4 복사용지', '80g 2,500매/박스', 'BOX', 'BOX', 5, 1, 3, '본사 총무팀', '', ''),
    ('PR2026120006', 2, '발주완료', '002118', '사무용 의자', '메쉬형', 'EA', 'EA', 1, 1, 6, '본사 총무팀', 'CH-2200', ''),
    ('PR2026120006', 3, '발주완료', '002204', '레이저 프린터 토너', '검정 / 3,000매', 'EA', 'EA', 2, 1, 9, '본사 총무팀', 'TN-3480', ''),
    ('PR2026120007', 1, '구매요청접수', '003015', '청소 용역', '사무동 3개층', '월', '월', 6, 1, 12, '본사 IT운영팀', '', '긴급 납품 요망'),
    ('PR2026120007', 2, '구매요청접수', '003027', '전산 유지보수', '서버 12식', '월', '월', 12, 1, 12, '본사 IT운영팀', '', ''),
    ('PR2026120007', 3, '구매요청접수', '003008', '시설 경비 용역', '24시간 2인 1조', '월', '월', 6, 1, 12, '본사 IT운영팀', '', ''),
    ('PR2026120008', 1, '보류', '004002', '업무용 노트북', '14인치 / 16GB', 'EA', 'EA', 1, 1, 17, '본사 물류팀', 'NB-1416', ''),
    ('PR2026120009', 1, '작성중', '001044', '전기 설비 공사', '수변전 설비 증설', '식', '식', 1, 1, 1, '본사 설비팀', '', ''),
    ('PR2026120009', 2, '작성중', '001052', '소방 설비 보강', '스프링클러 교체', '식', '식', 1, 1, 1, '본사 설비팀', '', ''),
    ('PR2026120010', 1, '구매요청', '003015', '청소 용역', '사무동 3개층', '월', '월', 6, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120010', 2, '구매요청', '003027', '전산 유지보수', '서버 12식', '월', '월', 12, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120010', 3, '구매요청', '003008', '시설 경비 용역', '24시간 2인 1조', '월', '월', 6, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120011', 1, '구매요청접수', '002415', '볼펜', '0.5mm 흑색', 'EA', 'BOX', 1, 12, 18, '본사 PMO', '', '긴급 납품 요망'),
    ('PR2026120011', 2, '구매요청접수', '002031', 'A4 복사용지', '80g 2,500매/박스', 'BOX', 'BOX', 5, 1, 1, '본사 PMO', '', ''),
    ('PR2026120011', 3, '구매요청접수', '002118', '사무용 의자', '메쉬형', 'EA', 'EA', 1, 1, 4, '본사 PMO', 'CH-2200', ''),
    ('PR2026120011', 4, '구매요청접수', '002204', '레이저 프린터 토너', '검정 / 3,000매', 'EA', 'EA', 2, 1, 7, '본사 PMO', 'TN-3480', ''),
    ('PR2026120012', 1, '발주완료', '001019', '종합 건축 공사', '연면적 1,200㎡', '식', '식', 1, 1, 1, '본사 안전환경팀', '', ''),
    ('PR2026120013', 1, '구매요청접수', '004011', '지게차', '2.5톤 전동식', '대', '대', 1, 1, 12, '본사 영업기획팀', 'FL-25E', ''),
    ('PR2026120013', 2, '구매요청접수', '004002', '업무용 노트북', '14인치 / 16GB', 'EA', 'EA', 1, 1, 15, '본사 영업기획팀', 'NB-1416', ''),
    ('PR2026120014', 1, '반려', '003027', '전산 유지보수', '서버 12식', '월', '월', 12, 1, 12, '본사 총무팀', '', '긴급 납품 요망'),
    ('PR2026120014', 2, '반려', '003008', '시설 경비 용역', '24시간 2인 1조', '월', '월', 6, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120014', 3, '반려', '003015', '청소 용역', '사무동 3개층', '월', '월', 6, 1, 12, '본사 총무팀', '', ''),
    ('PR2026120015', 1, '구매요청접수', '002310', '27인치 모니터', 'QHD / IPS', 'EA', 'EA', 1, 1, 6, '본사 PMO', 'MN-27Q5', ''),
    ('PR2026120015', 2, '구매요청접수', '002377', '사무용 책상', '1400x700', 'EA', 'EA', 1, 1, 9, '본사 PMO', 'DK-1407', ''),
    ('PR2026120015', 3, '구매요청접수', '002415', '볼펜', '0.5mm 흑색', 'EA', 'BOX', 1, 12, 12, '본사 PMO', '', ''),
    ('PR2026120015', 4, '구매요청접수', '002031', 'A4 복사용지', '80g 2,500매/박스', 'BOX', 'BOX', 5, 1, 15, '본사 PMO', '', '')
ON CONFLICT DO NOTHING;

-- 첨부파일 (목록 표시용 정보만. 실제 파일 저장·다운로드는 아직 없음)
INSERT INTO attach_file (file_id, ref_type, ref_id, file_name, file_size, sort_order) VALUES
    ('F0301', 'PURCHASE_REQUEST', 'PR2026120003', '경비용역_과업지시서.pdf', 482133, 1),
    ('F0401', 'PURCHASE_REQUEST', 'PR2026120004', '전기설비_설계도면.dwg', 3215870, 1),
    ('F0402', 'PURCHASE_REQUEST', 'PR2026120004', '공사내역서.xlsx', 88412, 2),
    ('F1201', 'PURCHASE_REQUEST', 'PR2026120012', '소방설비_점검결과.pdf', 1204551, 1)
ON CONFLICT (file_id) DO NOTHING;

-- 구매요청번호 채번: 샘플이 PR2026120001~0015를 쓰므로 2026년 12월은 16번부터 발급
INSERT INTO doc_no_seq (doc_type, yyyymm, last_seq) VALUES ('PR', '202612', 15)
ON CONFLICT DO NOTHING;
