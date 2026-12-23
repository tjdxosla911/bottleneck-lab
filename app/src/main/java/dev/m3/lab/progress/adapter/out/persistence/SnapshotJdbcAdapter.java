package dev.m3.lab.progress.adapter.out.persistence;

import dev.m3.lab.progress.application.port.out.SnapshotPort;
import dev.m3.lab.progress.domain.ProgressResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * JPA has no upsert, and merge() is select-then-write (racy). A native INSERT ... ON CONFLICT on the natural key
 * is one atomic statement; batched through JDBC for the full rebuild.
 */
@Component
class SnapshotJdbcAdapter implements SnapshotPort {

    private static final String UPSERT = """
            INSERT INTO progress_snapshot (node_id, base_date, measured, percent, weight, unmeasured, reason, policy_version, computed_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (node_id, base_date) DO UPDATE SET
              measured = EXCLUDED.measured, percent = EXCLUDED.percent, weight = EXCLUDED.weight,
              unmeasured = EXCLUDED.unmeasured, reason = EXCLUDED.reason,
              policy_version = EXCLUDED.policy_version, computed_at = EXCLUDED.computed_at
            """;
    private static final int BATCH = 1_000;

    private final JdbcTemplate jdbc;

    SnapshotJdbcAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public int saveAll(Map<Long, ProgressResult> results, LocalDate baseDate, int policyVersion) {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        List<Map.Entry<Long, ProgressResult>> entries = new ArrayList<>(results.entrySet());
        jdbc.batchUpdate(UPSERT, entries, BATCH, (ps, e) -> bind(ps, e.getKey(), e.getValue(), baseDate, policyVersion, now));
        return entries.size();
    }

    @Override
    public void save(long nodeId, ProgressResult result, LocalDate baseDate, int policyVersion) {
        jdbc.update(UPSERT, ps -> bind(ps, nodeId, result, baseDate, policyVersion, Timestamp.valueOf(LocalDateTime.now())));
    }

    private static void bind(PreparedStatement ps, long nodeId, ProgressResult r, LocalDate baseDate, int version,
                             Timestamp now) throws SQLException {
        ps.setLong(1, nodeId);
        ps.setDate(2, Date.valueOf(baseDate));
        ps.setInt(6, r.unmeasured());
        ps.setInt(8, version);
        ps.setTimestamp(9, now);
        switch (r) {
            case ProgressResult.Measured m -> {
                ps.setBoolean(3, true);
                ps.setDouble(4, m.percent());
                ps.setDouble(5, m.weight());
                ps.setNull(7, Types.VARCHAR);
            }
            case ProgressResult.NotMeasured n -> {
                ps.setBoolean(3, false);
                ps.setNull(4, Types.NUMERIC);
                ps.setNull(5, Types.NUMERIC);
                ps.setString(7, n.reason());
            }
        }
    }
}
