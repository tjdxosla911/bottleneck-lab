package dev.m3.lab.dealer.adapter.out.persistence;

import dev.m3.lab.dealer.application.port.out.DealerDashboardPort;
import dev.m3.lab.dealer.application.port.out.DealerDataPort;
import dev.m3.lab.dealer.domain.DataSize;
import dev.m3.lab.dealer.domain.DealerRow;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reporting SQL, run as written: the point of the lab is the SQL's shape, so no ORM sits in between.
 * Lab 5 alone runs on Oracle (the real project did); its pool is built here, so the app's main PostgreSQL
 * data source stays the auto-configured one. The pool connects on first use: the app starts even if Oracle is down.
 */
@Component
class DealerJdbcAdapter implements DealerDashboardPort, DealerDataPort {

    private static final String THIS_MONTH = "due_on >= TRUNC(SYSDATE, 'MM') AND due_on < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)";
    private static final String LOGICAL_READS = "SELECT s.value FROM v$mystat s JOIN v$statname n"
            + " ON n.statistic# = s.statistic# WHERE n.name = 'session logical reads'";

    private final JdbcTemplate jdbc;
    /** Seeding runs for a minute or two: no query timeout there. */
    private final JdbcTemplate admin;

    DealerJdbcAdapter(@Value("${lab.oracle.url}") String url, @Value("${lab.oracle.username}") String username,
                      @Value("${lab.oracle.password}") String password) {
        DataSource oracle = DataSourceBuilder.create().url(url).username(username).password(password).build();
        this.jdbc = new JdbcTemplate(oracle);
        this.jdbc.setQueryTimeout(60);
        this.jdbc.setFetchSize(500);
        this.admin = new JdbcTemplate(oracle);
    }

    @Override
    public List<DealerRow> query(String sql) {
        return jdbc.query(sql, (rs, i) -> new DealerRow(rs.getInt("id"), rs.getString("name"), rs.getString("region"),
                rs.getLong("paid_amount"), rs.getLong("paid_count"), rs.getLong("wait_amount"), rs.getLong("techs"),
                rs.getLong("helpers"), rs.getLong("on_site_today"), rs.getLong("jobs_this_month")));
    }

    /** The seed script's statements are separated by a line holding only "/", as in SQL*Plus. */
    @Override
    public void reseed(int dealers) {
        String script;
        try {
            script = new ClassPathResource("dealer/seed-dealer.sql").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String sql = script.replaceAll("(?m)^--.*\\n", "").replace(":dealers", Integer.toString(dealers));
        for (String statement : sql.split("(?m)^/\\s*$")) {
            if (!statement.isBlank()) {
                admin.execute(statement.strip());
            }
        }
    }

    @Override
    public DataSize size() {
        return admin.queryForObject("SELECT (SELECT COUNT(*) FROM dl_dealer), (SELECT COUNT(*) FROM dl_job),"
                + " (SELECT COUNT(*) FROM dl_assignment), (SELECT COUNT(*) FROM dl_payment),"
                + " (SELECT COUNT(*) FROM dl_payment WHERE " + THIS_MONTH + ") FROM dual",
                (rs, i) -> new DataSize(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5)));
    }

    /** Oracle's "blocks read": session logical reads (consistent gets) before and after, on one connection. */
    @Override
    public long blocksRead(String sql) {
        return admin.execute((ConnectionCallback<Long>) con -> {
            long before = logicalReads(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setFetchSize(500);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) { /* read every row, as the screen does */ }
                }
            }
            return logicalReads(con) - before;
        });
    }

    private static long logicalReads(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOGICAL_READS); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
