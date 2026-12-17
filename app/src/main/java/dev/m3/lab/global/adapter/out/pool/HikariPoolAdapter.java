package dev.m3.lab.global.adapter.out.pool;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import dev.m3.lab.global.application.port.in.PoolStatusQuery.PoolStatus;
import dev.m3.lab.global.application.port.out.ConnectionPoolPort;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.SQLException;

/** The only class that knows the pool is Hikari. Pool settings themselves live in application.yml. */
@Component
class HikariPoolAdapter implements ConnectionPoolPort {

    private final HikariDataSource dataSource;

    HikariPoolAdapter(DataSource dataSource) throws SQLException {
        this.dataSource = dataSource.unwrap(HikariDataSource.class);
    }

    @Override
    public PoolStatus status() {
        HikariPoolMXBean pool = dataSource.getHikariPoolMXBean();
        return new PoolStatus(pool.getActiveConnections(), pool.getIdleConnections(),
                pool.getThreadsAwaitingConnection(), dataSource.getMaximumPoolSize());
    }
}
