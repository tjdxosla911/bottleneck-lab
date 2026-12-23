package dev.m3.lab.dealer.adapter.out.persistence;

import dev.m3.lab.dealer.application.port.out.DealerDashboardPort;
import dev.m3.lab.dealer.domain.DealerRow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;

/** Reporting SQL, run as written: the point of the lab is the SQL's shape, so no ORM sits in between. */
@Component
class DealerJdbcAdapter implements DealerDashboardPort {

    private final JdbcTemplate jdbc;

    DealerJdbcAdapter(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.jdbc.setQueryTimeout(60);
    }

    @Override
    public List<DealerRow> query(String sql) {
        return jdbc.query(sql, (rs, i) -> new DealerRow(rs.getInt("id"), rs.getString("name"), rs.getString("region"),
                rs.getLong("paid_amount"), rs.getLong("paid_count"), rs.getLong("wait_amount"), rs.getLong("techs"),
                rs.getLong("helpers"), rs.getLong("on_site_today"), rs.getLong("jobs_this_month")));
    }
}
