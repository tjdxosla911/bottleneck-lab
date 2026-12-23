-- Lab 5 seed: psql -v dealers=100 -f bench/seed-dealer.sql
-- Fake data only. Each dealer: 30 workers (12 technicians, 18 helpers, 1 in 10 inactive), 3 jobs a day
-- from 5 years ago to 30 days ahead, 1 technician + 2 helpers on every job day, one payment per worker per job.
TRUNCATE dl_payment, dl_assignment, dl_job, dl_worker, dl_dealer;
INSERT INTO dl_dealer SELECT g, '대리점 ' || lpad(g::text, 3, '0'),
  (ARRAY['서울','경기','인천','강원','충북','충남','대전','전북','전남','광주','경북','경남','대구','울산','부산','제주'])[1 + g % 16]
  FROM generate_series(1, :dealers) g;
INSERT INTO dl_worker SELECT (d - 1) * 30 + w, d, '작업자 ' || ((d - 1) * 30 + w),
  CASE WHEN w <= 12 THEN 'TECH' ELSE 'HELPER' END, (w % 10) <> 0
  FROM generate_series(1, :dealers) d, generate_series(1, 30) w;
INSERT INTO dl_job SELECT row_number() OVER (), d, '현장 ' || d || '-' || day || '-' || k,
  CASE WHEN k = 1 THEN '창호' WHEN k = 2 THEN '장식재' ELSE '특판' END,
  (current_date - day), (current_date - day) + (1 + (d + day + k) % 3)
  FROM generate_series(1, :dealers) d, generate_series(-30, 365 * 5) day, generate_series(1, 3) k;
-- each job: 1 technician + 2 helpers, every day of the job
INSERT INTO dl_assignment SELECT row_number() OVER (), j.id, (j.dealer_id - 1) * 30 + w.slot, gs::date
  FROM dl_job j
  CROSS JOIN LATERAL (VALUES (1 + j.id % 12), (13 + j.id % 18), (13 + (j.id + 7) % 18)) w(slot)
  CROSS JOIN LATERAL generate_series(j.start_date, j.end_date, interval '1 day') gs;
-- one payment per worker per job, due 10 days after the job; 3% of past ones still unpaid
INSERT INTO dl_payment SELECT row_number() OVER (), job_id, worker_id,
  CASE WHEN worker_id % 30 BETWEEN 1 AND 12 THEN 250000 ELSE 150000 END * count(*),
  max(work_date) + 10,
  CASE WHEN max(work_date) + 10 >= current_date OR job_id % 33 = 0 THEN 'WAIT' ELSE 'PAID' END
  FROM dl_assignment GROUP BY job_id, worker_id;
VACUUM ANALYZE dl_dealer, dl_worker, dl_job, dl_assignment, dl_payment;
