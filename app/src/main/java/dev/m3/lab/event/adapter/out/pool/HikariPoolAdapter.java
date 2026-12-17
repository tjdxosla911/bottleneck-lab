package dev.m3.lab.event.adapter.out.pool;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import dev.m3.lab.event.application.port.in.PoolStatusQuery.PoolStatus;
import dev.m3.lab.event.application.port.out.ConnectionPoolPort;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.SQLException;

@Component
class HikariPoolAdapter implements ConnectionPoolPort {

    private final DataSource dataSource;

    HikariPoolAdapter(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public PoolStatus status() {
        try {
            HikariPoolMXBean pool = dataSource.unwrap(HikariDataSource.class).getHikariPoolMXBean();
            return new PoolStatus(pool.getActiveConnections(), pool.getThreadsAwaitingConnection());
        } catch (SQLException e) {
            throw new IllegalStateException("not a Hikari pool", e);
        }
    }
}
