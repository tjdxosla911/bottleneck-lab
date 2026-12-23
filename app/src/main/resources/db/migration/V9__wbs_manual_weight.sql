-- Lab 4 Before: every node carries a weight typed by a person (parents too).
-- Different from progress_snapshot.weight, which is a calculated result.
ALTER TABLE wbs_node ADD COLUMN manual_weight NUMERIC(8,1);

UPDATE wbs_node SET manual_weight = v.w
FROM (VALUES
  (2, 20), (3, 50), (4, 50),                      -- 분석
  (5, 20), (6, 50), (8, 50),                      -- 설계 (DB 설계 7: empty on purpose)
  (9, 40), (10, 30), (11, 40), (12, 15), (13, 15),-- 개발
  (14, 20), (15, 50), (16, 50)                    -- 테스트
) AS v(id, w)
WHERE wbs_node.id = v.id AND wbs_node.project_id = 1;
-- Root (1) stays empty; project 2 stays empty.
