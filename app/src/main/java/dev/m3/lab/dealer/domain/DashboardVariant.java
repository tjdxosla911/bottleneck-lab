package dev.m3.lab.dealer.domain;

/**
 * The same dealer main screen, two ways. Both read the same tables with the same indexes and the same
 * sargable month range; only the shape of the SQL differs.
 */
public enum DashboardVariant {

    /** Legacy shape: one scalar subquery per figure per dealer, each re-reading this month's payments of every dealer. */
    BEFORE("""
            SELECT d.id, d.name, d.region,
              (SELECT COALESCE(SUM(p.amount), 0) FROM dl_payment p JOIN dl_job j ON j.id = p.job_id
                WHERE j.dealer_id = d.id AND p.status = 'PAID' AND p.due_on >= date_trunc('month', current_date)::date AND p.due_on < (date_trunc('month', current_date) + interval '1 month')::date) AS paid_amount,
              (SELECT COUNT(*) FROM dl_payment p JOIN dl_job j ON j.id = p.job_id
                WHERE j.dealer_id = d.id AND p.status = 'PAID' AND p.due_on >= date_trunc('month', current_date)::date AND p.due_on < (date_trunc('month', current_date) + interval '1 month')::date) AS paid_count,
              (SELECT COALESCE(SUM(p.amount), 0) FROM dl_payment p JOIN dl_job j ON j.id = p.job_id
                WHERE j.dealer_id = d.id AND p.status = 'WAIT' AND p.due_on >= date_trunc('month', current_date)::date AND p.due_on < (date_trunc('month', current_date) + interval '1 month')::date) AS wait_amount,
              (SELECT COUNT(*) FROM dl_worker w WHERE w.dealer_id = d.id AND w.grade = 'TECH' AND w.active) AS techs,
              (SELECT COUNT(*) FROM dl_worker w WHERE w.dealer_id = d.id AND w.grade = 'HELPER' AND w.active) AS helpers,
              (SELECT COUNT(DISTINCT a.worker_id) FROM dl_assignment a JOIN dl_job j ON j.id = a.job_id
                WHERE j.dealer_id = d.id AND a.work_date = current_date) AS on_site_today,
              (SELECT COUNT(*) FROM dl_job j WHERE j.dealer_id = d.id AND j.start_date >= date_trunc('month', current_date)::date AND j.start_date < (date_trunc('month', current_date) + interval '1 month')::date) AS jobs_this_month
            FROM dl_dealer d ORDER BY d.id
            """),

    /** Aggregate each table once (GROUP BY dealer), then join the small results to the dealer list. */
    AFTER("""
            WITH pay AS (
              SELECT j.dealer_id,
                     SUM(p.amount) FILTER (WHERE p.status = 'PAID') AS paid_amount,
                     COUNT(*)      FILTER (WHERE p.status = 'PAID') AS paid_count,
                     SUM(p.amount) FILTER (WHERE p.status = 'WAIT') AS wait_amount
              FROM dl_payment p JOIN dl_job j ON j.id = p.job_id
              WHERE p.due_on >= date_trunc('month', current_date)::date AND p.due_on < (date_trunc('month', current_date) + interval '1 month')::date
              GROUP BY j.dealer_id),
            crew AS (
              SELECT dealer_id, COUNT(*) FILTER (WHERE grade = 'TECH') AS techs, COUNT(*) FILTER (WHERE grade = 'HELPER') AS helpers
              FROM dl_worker WHERE active GROUP BY dealer_id),
            today AS (
              SELECT j.dealer_id, COUNT(DISTINCT a.worker_id) AS on_site_today
              FROM dl_assignment a JOIN dl_job j ON j.id = a.job_id WHERE a.work_date = current_date GROUP BY j.dealer_id),
            jobs AS (
              SELECT dealer_id, COUNT(*) AS jobs_this_month FROM dl_job
              WHERE start_date >= date_trunc('month', current_date)::date AND start_date < (date_trunc('month', current_date) + interval '1 month')::date
              GROUP BY dealer_id)
            SELECT d.id, d.name, d.region, COALESCE(pay.paid_amount, 0) AS paid_amount, COALESCE(pay.paid_count, 0) AS paid_count,
                   COALESCE(pay.wait_amount, 0) AS wait_amount, COALESCE(crew.techs, 0) AS techs, COALESCE(crew.helpers, 0) AS helpers,
                   COALESCE(today.on_site_today, 0) AS on_site_today, COALESCE(jobs.jobs_this_month, 0) AS jobs_this_month
            FROM dl_dealer d LEFT JOIN pay ON pay.dealer_id = d.id LEFT JOIN crew ON crew.dealer_id = d.id
                 LEFT JOIN today ON today.dealer_id = d.id LEFT JOIN jobs ON jobs.dealer_id = d.id
            ORDER BY d.id
            """);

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
