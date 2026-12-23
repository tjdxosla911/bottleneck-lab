-- Work items form a traceability chain under each WBS task:
-- 요구사항 > 설계 > 개발 > 테스트 (> 결함) > 이행 > 산출물.
ALTER TABLE pms_work_item ADD COLUMN parent_id BIGINT REFERENCES pms_work_item (id);

INSERT INTO pms_workflow VALUES ('DES', '설계'), ('TST', '테스트'), ('MIG', '이행'), ('DOC', '산출물');

INSERT INTO pms_step VALUES
 ('DES', 'DRAFT',    '작성',     10, 1),
 ('DES', 'REVIEW',   '검토요청', 50, 2),
 ('DES', 'APPROVED', '승인',    100, 3),
 ('TST', 'READY',    '준비',     10, 1),
 ('TST', 'RUNNING',  '수행중',   40, 2),
 ('TST', 'RAN',      '수행완료', 80, 3),
 ('TST', 'PASSED',   '합격',    100, 4),
 ('MIG', 'PLAN',     '계획',     10, 1),
 ('MIG', 'REHEARSE', '리허설',   50, 2),
 ('MIG', 'DONE',     '이행완료', 90, 3),
 ('MIG', 'CONFIRMED','확인',    100, 4),
 ('DOC', 'DRAFT',    '작성',     10, 1),
 ('DOC', 'SUBMITTED','제출',     60, 2),
 ('DOC', 'APPROVED', '승인',    100, 3);

INSERT INTO pms_transition VALUES
 ('DES-submit',   'DES', 'DRAFT',    'REVIEW',   'FORWARD', 'ASSIGNEE', TRUE,  '검토 요청',        1),
 ('DES-approve',  'DES', 'REVIEW',   'APPROVED', 'FORWARD', 'REVIEWER', FALSE, '승인',             2),
 ('DES-back',     'DES', 'REVIEW',   'DRAFT',    'REJECT',  'REVIEWER', FALSE, '반려 · 작성으로',   3),
 ('TST-run',      'TST', 'READY',    'RUNNING',  'FORWARD', 'ASSIGNEE', TRUE,  '수행 시작',        1),
 ('TST-ran',      'TST', 'RUNNING',  'RAN',      'FORWARD', 'ASSIGNEE', TRUE,  '수행 완료',        2),
 ('TST-pass',     'TST', 'RAN',      'PASSED',   'FORWARD', 'REVIEWER', FALSE, '합격',             3),
 ('TST-back',     'TST', 'RAN',      'RUNNING',  'REJECT',  'REVIEWER', FALSE, '반려 · 재수행',     4),
 ('MIG-rehearse', 'MIG', 'PLAN',     'REHEARSE', 'FORWARD', 'ASSIGNEE', TRUE,  '리허설 시작',      1),
 ('MIG-done',     'MIG', 'REHEARSE', 'DONE',     'FORWARD', 'ASSIGNEE', TRUE,  '이행 완료',        2),
 ('MIG-confirm',  'MIG', 'DONE',     'CONFIRMED','FORWARD', 'PM',       FALSE, '이행 확인',        3),
 ('MIG-back',     'MIG', 'DONE',     'REHEARSE', 'REJECT',  'PM',       FALSE, '반려 · 리허설로',   4),
 ('DOC-submit',   'DOC', 'DRAFT',    'SUBMITTED','FORWARD', 'ASSIGNEE', TRUE,  '제출',             1),
 ('DOC-approve',  'DOC', 'SUBMITTED','APPROVED', 'FORWARD', 'PM',       FALSE, '승인',             2),
 ('DOC-back',     'DOC', 'SUBMITTED','DRAFT',    'REJECT',  'PM',       FALSE, '반려 · 작성으로',   3);
