package dev.m3.lab.dealer.domain;

/**
 * One dealer owner's home screen, two ways, in Oracle SQL (the real project ran on Oracle). Both take :dealerId,
 * read the same tables with the same indexes, and return the same figures; only the shape of the SQL differs.
 * "To be paid" covers every unpaid payment, so it reaches back through the dealer's whole job history.
 */
public enum DashboardVariant {

    /**
     * Legacy shape: join everything the screen needs in one go, then aggregate. Workers join on the dealer, and
     * assignments and payments join on the job, so every row multiplies the others; COUNT(DISTINCT) and a
     * ROW_NUMBER per payment undo the duplicates afterwards.
     */
    BEFORE("""
            SELECT MAX(x.dealer_id) AS dealer_id, MAX(x.name) AS name, MAX(x.region) AS region,
              COUNT(DISTINCT CASE WHEN x.start_date >= TRUNC(SYSDATE, 'MM') AND x.end_date < TRUNC(SYSDATE) THEN x.job_id END) AS jobs_done,
              COUNT(DISTINCT CASE WHEN x.start_date >= TRUNC(SYSDATE, 'MM') AND x.start_date <= TRUNC(SYSDATE)
                                   AND x.end_date >= TRUNC(SYSDATE) THEN x.job_id END) AS jobs_doing,
              COUNT(DISTINCT CASE WHEN x.start_date > TRUNC(SYSDATE) AND x.start_date < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1) THEN x.job_id END) AS jobs_planned,
              NVL(SUM(CASE WHEN x.pay_rn = 1 AND x.status = 'PAID' AND x.due_on >= TRUNC(SYSDATE, 'MM')
                            AND x.due_on < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1) THEN x.amount END), 0) AS paid_this_month,
              NVL(SUM(CASE WHEN x.pay_rn = 1 AND x.status = 'WAIT' THEN x.amount END), 0) AS to_be_paid,
              COUNT(DISTINCT CASE WHEN x.grade = 'TECH' AND x.active = 1 THEN x.worker_id END) AS techs,
              COUNT(DISTINCT CASE WHEN x.grade = 'HELPER' AND x.active = 1 THEN x.worker_id END) AS helpers,
              COUNT(DISTINCT CASE WHEN x.work_date = TRUNC(SYSDATE) THEN x.on_site_worker END) AS on_site_today
            FROM (
              SELECT d.id AS dealer_id, d.name, d.region, j.id AS job_id, j.start_date, j.end_date,
                     w.id AS worker_id, w.grade, w.active, a.worker_id AS on_site_worker, a.work_date,
                     p.amount, p.status, p.due_on,
                     ROW_NUMBER() OVER (PARTITION BY p.id ORDER BY a.id, w.id) AS pay_rn
              FROM dl_dealer d
              JOIN dl_worker w ON w.dealer_id = d.id
              JOIN dl_job j ON j.dealer_id = d.id
              LEFT JOIN dl_assignment a ON a.job_id = j.id
              LEFT JOIN dl_payment p ON p.job_id = j.id
              WHERE d.id = :dealerId) x
            """),

    /** Aggregation split: each table is aggregated on its own for this dealer, then the one-row results are joined. */
    AFTER("""
            WITH jobs AS (
              SELECT COUNT(CASE WHEN end_date < TRUNC(SYSDATE) THEN 1 END) AS jobs_done,
                     COUNT(CASE WHEN start_date <= TRUNC(SYSDATE) AND end_date >= TRUNC(SYSDATE) THEN 1 END) AS jobs_doing,
                     COUNT(CASE WHEN start_date > TRUNC(SYSDATE) THEN 1 END) AS jobs_planned
              FROM dl_job
              WHERE dealer_id = :dealerId AND start_date >= TRUNC(SYSDATE, 'MM') AND start_date < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)),
            pay AS (
              SELECT NVL(SUM(CASE WHEN p.status = 'PAID' AND p.due_on >= TRUNC(SYSDATE, 'MM')
                                   AND p.due_on < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1) THEN p.amount END), 0) AS paid_this_month,
                     NVL(SUM(CASE WHEN p.status = 'WAIT' THEN p.amount END), 0) AS to_be_paid
              FROM dl_payment p JOIN dl_job j ON j.id = p.job_id
              WHERE j.dealer_id = :dealerId),
            crew AS (
              SELECT COUNT(CASE WHEN grade = 'TECH' THEN 1 END) AS techs, COUNT(CASE WHEN grade = 'HELPER' THEN 1 END) AS helpers
              FROM dl_worker WHERE dealer_id = :dealerId AND active = 1),
            today AS (
              SELECT COUNT(DISTINCT a.worker_id) AS on_site_today
              FROM dl_assignment a JOIN dl_job j ON j.id = a.job_id
              WHERE j.dealer_id = :dealerId AND a.work_date = TRUNC(SYSDATE))
            SELECT d.id AS dealer_id, d.name, d.region, jobs.jobs_done, jobs.jobs_doing, jobs.jobs_planned,
                   pay.paid_this_month, pay.to_be_paid, crew.techs, crew.helpers, today.on_site_today
            FROM dl_dealer d CROSS JOIN jobs CROSS JOIN pay CROSS JOIN crew CROSS JOIN today
            WHERE d.id = :dealerId
            """);

    /** Benchmark only: how many rows BEFORE's join builds before it aggregates (the FROM clause of BEFORE, counted). */
    public static final String BEFORE_JOIN_ROWS = """
            SELECT COUNT(*)
            FROM dl_dealer d
            JOIN dl_worker w ON w.dealer_id = d.id
            JOIN dl_job j ON j.dealer_id = d.id
            LEFT JOIN dl_assignment a ON a.job_id = j.id
            LEFT JOIN dl_payment p ON p.job_id = j.id
            WHERE d.id = :dealerId
            """;

    /** This month's job list under the figures. Not part of the comparison: both variants run this same query. */
    public static final String JOB_LIST = """
            SELECT j.id, j.site_name, j.product, j.start_date, j.end_date,
                   NVL(SUM(p.amount), 0) AS amount, NVL(SUM(CASE WHEN p.status = 'PAID' THEN p.amount END), 0) AS paid
            FROM dl_job j LEFT JOIN dl_payment p ON p.job_id = j.id
            WHERE j.dealer_id = :dealerId
              AND j.start_date >= TRUNC(SYSDATE, 'MM') AND j.start_date < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)
            GROUP BY j.id, j.site_name, j.product, j.start_date, j.end_date
            ORDER BY j.start_date DESC, j.id
            """;

    private final String sql;

    DashboardVariant(String sql) {
        this.sql = sql;
    }

    public String sql() {
        return sql;
    }

    public static DashboardVariant parse(String s) {
        return valueOf(s.trim().toUpperCase());
    }
}
