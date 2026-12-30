-- Lab 5 seed (Oracle), run by the app: POST /lab/dealer/seed?dealers=N&years=Y (token-protected).
-- :dealers and :years are replaced by N and Y.
-- Statements are separated by a line holding only "/". Fake data only. Each dealer: 30 workers (12 technicians,
-- 18 helpers, 1 in 10 inactive), 3 jobs a day from Y years ago to 30 days ahead, 1 technician + 2 helpers on every
-- job day, one payment per worker per job, due 10 days after the job's last day; 1 in 33 past jobs still unpaid.
BEGIN
  FOR t IN (SELECT table_name FROM user_tables WHERE table_name IN ('DL_PAYMENT','DL_ASSIGNMENT','DL_JOB','DL_WORKER','DL_DEALER')) LOOP
    EXECUTE IMMEDIATE 'DROP TABLE ' || t.table_name || ' CASCADE CONSTRAINTS PURGE';
  END LOOP;
END;
/
CREATE TABLE dl_dealer (id NUMBER(9) PRIMARY KEY, name VARCHAR2(40 CHAR) NOT NULL, region VARCHAR2(20 CHAR) NOT NULL)
/
CREATE TABLE dl_worker (id NUMBER(9) PRIMARY KEY, dealer_id NUMBER(9) NOT NULL REFERENCES dl_dealer (id),
  name VARCHAR2(20 CHAR) NOT NULL, grade VARCHAR2(10) NOT NULL, active NUMBER(1) NOT NULL)
/
CREATE TABLE dl_job (id NUMBER(9) PRIMARY KEY, dealer_id NUMBER(9) NOT NULL REFERENCES dl_dealer (id),
  site_name VARCHAR2(60 CHAR) NOT NULL, product VARCHAR2(10 CHAR) NOT NULL, start_date DATE NOT NULL, end_date DATE NOT NULL)
/
CREATE TABLE dl_assignment (id NUMBER(12) PRIMARY KEY, job_id NUMBER(9) NOT NULL, worker_id NUMBER(9) NOT NULL, work_date DATE NOT NULL)
/
-- No dealer_id here on purpose: like the legacy schema, a payment reaches its dealer through the job.
CREATE TABLE dl_payment (id NUMBER(12) PRIMARY KEY, job_id NUMBER(9) NOT NULL, worker_id NUMBER(9) NOT NULL,
  amount NUMBER(12) NOT NULL, due_on DATE NOT NULL, status VARCHAR2(10) NOT NULL)
/
INSERT INTO dl_dealer
SELECT LEVEL, '대리점 ' || LPAD(LEVEL, 3, '0'),
       DECODE(MOD(LEVEL, 16), 0,'서울',1,'경기',2,'인천',3,'강원',4,'충북',5,'충남',6,'대전',7,'전북',
                              8,'전남',9,'광주',10,'경북',11,'경남',12,'대구',13,'울산',14,'부산','제주')
FROM dual CONNECT BY LEVEL <= :dealers
/
INSERT INTO dl_worker
SELECT (d.id - 1) * 30 + w.n, d.id, '작업자 ' || ((d.id - 1) * 30 + w.n),
       CASE WHEN w.n <= 12 THEN 'TECH' ELSE 'HELPER' END, CASE WHEN MOD(w.n, 10) = 0 THEN 0 ELSE 1 END
FROM dl_dealer d CROSS JOIN (SELECT LEVEL n FROM dual CONNECT BY LEVEL <= 30) w
/
INSERT /*+ APPEND */ INTO dl_job
SELECT ROWNUM, d.id, DECODE(MOD(d.id + dy.n * 3 + k.n, 8), 0,'한빛',1,'푸른숲',2,'새솔',3,'늘봄',4,'해든',5,'다온',6,'가람','마루')
         || '아파트 ' || (101 + MOD(dy.n * 7 + k.n, 12)) || '동',
       DECODE(k.n, 1, '창호', 2, '장식재', '특판'),
       TRUNC(SYSDATE) - dy.n, TRUNC(SYSDATE) - dy.n + 1 + MOD(d.id + dy.n + k.n, 3)
FROM dl_dealer d
CROSS JOIN (SELECT LEVEL - 31 n FROM dual CONNECT BY LEVEL <= 365 * :years + 31) dy
CROSS JOIN (SELECT LEVEL n FROM dual CONNECT BY LEVEL <= 3) k
/
COMMIT
/
INSERT /*+ APPEND */ INTO dl_assignment
SELECT ROWNUM, j.id, (j.dealer_id - 1) * 30 + w.slot, j.start_date + o.n
FROM dl_job j
CROSS JOIN (SELECT LEVEL s FROM dual CONNECT BY LEVEL <= 3) ws
CROSS JOIN (SELECT LEVEL - 1 n FROM dual CONNECT BY LEVEL <= 4) o
CROSS APPLY (SELECT CASE ws.s WHEN 1 THEN 1 + MOD(j.id, 12) WHEN 2 THEN 13 + MOD(j.id, 18) ELSE 13 + MOD(j.id + 7, 18) END slot FROM dual) w
WHERE j.start_date + o.n <= j.end_date
/
COMMIT
/
INSERT /*+ APPEND */ INTO dl_payment
SELECT ROWNUM, job_id, worker_id, amount, due_on,
       CASE WHEN due_on >= TRUNC(SYSDATE) OR MOD(job_id, 33) = 0 THEN 'WAIT' ELSE 'PAID' END
FROM (SELECT job_id, worker_id,
             CASE WHEN MOD(worker_id, 30) BETWEEN 1 AND 12 THEN 250000 ELSE 150000 END * COUNT(*) amount,
             MAX(work_date) + 10 due_on
      FROM dl_assignment GROUP BY job_id, worker_id)
/
COMMIT
/
-- The same indexes serve BEFORE and AFTER.
CREATE INDEX idx_dl_worker_dealer ON dl_worker (dealer_id)
/
CREATE INDEX idx_dl_job_dealer_start ON dl_job (dealer_id, start_date)
/
CREATE INDEX idx_dl_assignment_job ON dl_assignment (job_id)
/
CREATE INDEX idx_dl_assignment_date ON dl_assignment (work_date)
/
CREATE INDEX idx_dl_payment_job ON dl_payment (job_id)
/
CREATE INDEX idx_dl_payment_due ON dl_payment (due_on)
/
BEGIN
  DBMS_STATS.GATHER_SCHEMA_STATS(USER, cascade => TRUE);
END;
/
