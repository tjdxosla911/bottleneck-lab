package dev.m3.lab.dealer.adapter.out.persistence;

import dev.m3.lab.dealer.application.port.out.DealerDashboardPort;
import dev.m3.lab.dealer.application.port.out.DealerDataPort;
import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DataSize;
import dev.m3.lab.dealer.domain.DealerHome;
import dev.m3.lab.dealer.domain.JobLine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Reporting SQL, run as written: the point of the lab is the SQL's shape, so no ORM sits in between.
 * Lab 5 alone runs on Oracle (the real project did); its pool is built here, so the app's main PostgreSQL
 * data source stays the auto-configured one. The pool connects on first use: the app starts even if Oracle is down.
 */
@Component
class DealerJdbcAdapter implements DealerDashboardPort, DealerDataPort {

    private static final String LOGICAL_READS = "SELECT s.value FROM v$mystat s JOIN v$statname n"
            + " ON n.statistic# = s.statistic# WHERE n.name = 'session logical reads'";

    private static final RowMapper<DealerHome> HOME = (rs, i) -> new DealerHome(rs.getInt("dealer_id"),
            rs.getString("name"), rs.getString("region"), rs.getLong("jobs_done"), rs.getLong("jobs_doing"),
            rs.getLong("jobs_planned"), rs.getLong("paid_this_month"), rs.getLong("to_be_paid"), rs.getLong("techs"),
            rs.getLong("helpers"), rs.getLong("on_site_today"));

    private final NamedParameterJdbcTemplate jdbc;

    /** Seeding runs for a minute or two: no query timeout there. */
    private final JdbcTemplate admin;

    DealerJdbcAdapter(@Value("${lab.oracle.url}") String url, @Value("${lab.oracle.username}") String username,
                      @Value("${lab.oracle.password}") String password) {
        DataSource oracle = DataSourceBuilder.create().url(url).username(username).password(password).build();
        JdbcTemplate timed = new JdbcTemplate(oracle);
        timed.setQueryTimeout(60);
        this.jdbc = new NamedParameterJdbcTemplate(timed);
        this.admin = new JdbcTemplate(oracle);
    }

    private static MapSqlParameterSource dealer(int dealerId) {
        return new MapSqlParameterSource("dealerId", dealerId);
    }

    @Override
    public Optional<DealerHome> home(String sql, int dealerId) {
        // Both variants return one row for an existing dealer; BEFORE returns a row of NULL ids for a missing one.
        return jdbc.query(sql, dealer(dealerId), HOME).stream().filter(h -> h.dealerId() == dealerId).findFirst();
    }

    @Override
    public List<JobLine> jobs(int dealerId) {
        return jdbc.query(DashboardVariant.JOB_LIST, dealer(dealerId), (rs, i) -> new JobLine(rs.getLong("id"),
                rs.getString("site_name"), rs.getString("product"), rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(), rs.getLong("amount"), rs.getLong("paid")));
    }

    /** The seed script's statements are separated by a line holding only "/", as in SQL*Plus. */
    @Override
    public void reseed(int dealers, int years) {
        String script;
        try {
            script = new ClassPathResource("dealer/seed-dealer.sql").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String sql = script.replaceAll("(?m)^--.*\\n", "")
                .replace(":dealers", Integer.toString(dealers)).replace(":years", Integer.toString(years));
        for (String statement : sql.split("(?m)^/\\s*$")) {
            if (!statement.isBlank()) {
                admin.execute(statement.strip());
            }
        }
    }

    @Override
    public DataSize size() {
        return admin.queryForObject("SELECT (SELECT COUNT(*) FROM dl_dealer),"
                + " (SELECT ROUND((MAX(start_date) - MIN(start_date) - 30) / 365) FROM dl_job),"
                + " (SELECT COUNT(*) FROM dl_job), (SELECT COUNT(*) FROM dl_assignment), (SELECT COUNT(*) FROM dl_payment)"
                + " FROM dual",
                (rs, i) -> new DataSize(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5)));
    }

    /** Oracle's "blocks read": session logical reads (consistent gets) before and after, on one connection. */
    @Override
    public long blocksRead(String sql, int dealerId) {
        return admin.execute((ConnectionCallback<Long>) con -> {
            long before = logicalReads(con);
            new NamedParameterJdbcTemplate(new SingleConnectionDataSource(con, true)).query(sql, dealer(dealerId), HOME);
            return logicalReads(con) - before;
        });
    }

    @Override
    public long count(String sql, int dealerId) {
        return new NamedParameterJdbcTemplate(admin).queryForObject(sql, dealer(dealerId), Long.class);
    }

    private static long logicalReads(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOGICAL_READS); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
