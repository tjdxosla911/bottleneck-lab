-- Lab 4 seed: fake data only.
INSERT INTO progress_policy VALUES
 (1, 'EQUAL',         TRUE, '하위 업무를 같은 비중으로 계산', TIMESTAMP '2026-12-01 09:00'),
 (2, 'PLANNED_HOURS', TRUE, '계획 공수가 큰 업무에 더 큰 비중', TIMESTAMP '2026-12-15 09:00');

-- Project 1: a small WBS with the data problems that show up in real operation.
INSERT INTO wbs_project VALUES (1, '데모 프로젝트 · 시스템 구축', 2);
INSERT INTO status_mapping VALUES
 (1, '대기', 'TODO'), (1, '진행', 'IN_PROGRESS'), (1, '완료', 'DONE'),
 (1, '완료됨', 'DONE');   -- added later by an admin; same meaning, new name

INSERT INTO wbs_node (id, project_id, parent_id, wbs_code, sort_key, name, status_name, progress, planned_hours) VALUES
 (1,  1, NULL, '1',     '0001',           '시스템 구축',   NULL,   NULL, NULL),
 (2,  1, 1,    '1.1',   '0001.0001',      '분석',          NULL,   NULL, NULL),
 (3,  1, 2,    '1.1.1', '0001.0001.0001', '요구사항 정의', '완료',   100,  40),
 (4,  1, 2,    '1.1.2', '0001.0001.0002', '현행 분석',     '완료됨',  70,  24),
 (5,  1, 1,    '1.2',   '0001.0002',      '설계',          NULL,   NULL, NULL),
 (6,  1, 5,    '1.2.1', '0001.0002.0001', '화면 설계',     '진행',    60,  80),
 (7,  1, 5,    '1.2.2', '0001.0002.0002', 'DB 설계',       '진행',    40,  NULL),
 (8,  1, 5,    '1.2.3', '0001.0002.0003', 'API 설계',      '대기',     0,  32),
 (9,  1, 1,    '1.3',   '0001.0003',      '개발',          NULL,   NULL, NULL),
 (10, 1, 9,    '1.3.1', '0001.0003.0001', '공통 모듈',     '진행',    30, 120),
 (11, 1, 9,    '1.3.2', '0001.0003.0002', '업무 화면',     '진행',  NULL, 200),
 (12, 1, 9,    '1.3.3', '0001.0003.0003', '배치',          '보류',    20,  60),
 (13, 1, 9,    '1.3.10','0001.0003.0010', '인터페이스',    '대기',     0,  48),
 (14, 1, 1,    '1.4',   '0001.0004',      '테스트',        NULL,   NULL, NULL),
 (15, 1, 14,   '1.4.1', '0001.0004.0001', '단위 테스트',   '대기',     0,  40),
 (16, 1, 14,   '1.4.2', '0001.0004.0002', '통합 테스트',   '대기',     0,  60);

-- Project 2: 105,051 nodes (1 root, 50 phases, 5,000 groups, 100,000 tasks) for the recalculation benchmark.
INSERT INTO wbs_project VALUES (2, '대형 프로젝트 · 10만 업무', 2);
INSERT INTO status_mapping VALUES (2, '대기', 'TODO'), (2, '진행', 'IN_PROGRESS'), (2, '완료', 'DONE');

INSERT INTO wbs_node (id, project_id, parent_id, wbs_code, sort_key, name)
VALUES (100000, 2, NULL, '1', '0001', '대형 프로젝트');

INSERT INTO wbs_node (id, project_id, parent_id, wbs_code, sort_key, name)
SELECT 100000 + p, 2, 100000, '1.' || p, '0001.' || lpad(p::text, 4, '0'), '단계 ' || p
FROM generate_series(1, 50) p;

INSERT INTO wbs_node (id, project_id, parent_id, wbs_code, sort_key, name)
SELECT 200000 + (p - 1) * 100 + g, 2, 100000 + p, '1.' || p || '.' || g,
       '0001.' || lpad(p::text, 4, '0') || '.' || lpad(g::text, 4, '0'), '묶음 ' || p || '-' || g
FROM generate_series(1, 50) p, generate_series(1, 100) g;

INSERT INTO wbs_node (id, project_id, parent_id, wbs_code, sort_key, name, status_name, progress, planned_hours)
SELECT 1000000 + k, 2, 200000 + (k - 1) / 20 + 1,
       '1.' || ((k - 1) / 2000 + 1) || '.' || (((k - 1) / 20) % 100 + 1) || '.' || ((k - 1) % 20 + 1),
       '0001.' || lpad(((k - 1) / 2000 + 1)::text, 4, '0') || '.' || lpad((((k - 1) / 20) % 100 + 1)::text, 4, '0')
              || '.' || lpad(((k - 1) % 20 + 1)::text, 4, '0'),
       '업무 ' || k,
       (ARRAY['대기','대기','대기','진행','진행','진행','진행','완료','완료','완료'])[1 + k % 10],
       CASE WHEN k % 10 < 3 THEN 0 WHEN k % 10 < 7 THEN (k * 7) % 100 ELSE 100 END,
       8 + k % 40
FROM generate_series(1, 100000) k;

ANALYZE wbs_node;
