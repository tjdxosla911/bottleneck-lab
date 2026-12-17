-- 10 departments x 20 projects, 1,000,000 tasks (~100k per department)
INSERT INTO project (name, department)
SELECT '프로젝트-' || lpad(g::text, 3, '0'),
       (ARRAY['경영지원팀','재무팀','인사팀','영업1팀','영업2팀','생산관리팀','품질팀','물류팀','IT개발팀','연구소'])[1 + (g - 1) / 20]
FROM generate_series(1, 200) g;

INSERT INTO task (project_id, wbs_code, name, assignee, status, planned_start, planned_end, progress, updated_at)
SELECT 1 + (g % 200),
       (1 + g % 9) || '.' || (1 + (g / 9) % 12) || '.' || (1 + (g / 108) % 15),
       '작업 ' || g || ' - ' || (ARRAY['요구사항 정의','화면 설계','DB 설계','API 개발','단위 테스트','통합 테스트','산출물 작성','고객 검수'])[1 + g % 8],
       (ARRAY['김','이','박','최','정','강','조','윤','장','임'])[1 + g % 10] || (ARRAY['민준','서연','도윤','지우','하준','서윤','시우','지민'])[1 + (g / 10) % 8],
       (ARRAY['TODO','IN_PROGRESS','IN_PROGRESS','DONE','HOLD'])[1 + (g / 200) % 5],
       DATE '2026-01-01' + (g % 300),
       DATE '2026-01-01' + (g % 300) + 5 + (g % 40),
       (g * 7) % 101,
       TIMESTAMP '2026-12-01 09:00' - ((g % 43200) || ' minutes')::interval
FROM generate_series(1, 1000000) g;

ANALYZE project;
ANALYZE task;
