package dev.m3.lab.progress.adapter.out.persistence;

import dev.m3.lab.progress.application.port.out.WorkItemPort;
import dev.m3.lab.progress.application.port.out.WorkloadBatchPort;
import dev.m3.lab.progress.application.port.out.WorkloadDataPort;
import dev.m3.lab.progress.application.port.out.WorkloadTreePort;
import dev.m3.lab.progress.domain.WorkItemRollup.Child;
import dev.m3.lab.progress.domain.WorkItemRollup.Item;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Statement;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Plain SQL on purpose: the batch is set-based (GROUP BY per level), and the save path is a handful of
 * indexed single-row statements. Rounding in SQL matches the domain: ROUND(x, 6) is HALF_UP for these values.
 */
@Component
class WorkloadJdbcAdapter implements WorkItemPort, WorkloadTreePort, WorkloadBatchPort, WorkloadDataPort {

    private final JdbcTemplate jdbc;
    private int lastRowsWritten;

    WorkloadJdbcAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---- work items

    @Override
    public long setProgress(long itemId, BigDecimal progress) {
        return taskOf(jdbc.queryForList("UPDATE work_item SET progress = ? WHERE id = ? RETURNING task_id",
                Long.class, progress, itemId), itemId);
    }

    @Override
    public long deactivate(long itemId) {
        return taskOf(jdbc.queryForList("UPDATE work_item SET active = FALSE WHERE id = ? RETURNING task_id",
                Long.class, itemId), itemId);
    }

    @Override
    public long add(long taskId, BigDecimal progress) {
        jdbc.update("INSERT INTO work_item (task_id, progress, active) VALUES (?, ?, TRUE)", taskId, progress);
        return taskId;
    }

    @Override
    public long delete(long itemId) {
        return taskOf(jdbc.queryForList("DELETE FROM work_item WHERE id = ? RETURNING task_id", Long.class, itemId), itemId);
    }

    private static long taskOf(List<Long> ids, long itemId) {
        if (ids.isEmpty()) throw new NoSuchElementException("work item " + itemId);
        return ids.getFirst();
    }

    @Override
    public List<Item> itemsOf(long taskId) {
        return jdbc.query("SELECT progress, active FROM work_item WHERE task_id = ?",
                (rs, i) -> new Item(rs.getBigDecimal(1), rs.getBoolean(2)), taskId);
    }

    // ---- tree

    @Override
    public List<Long> pathToRoot(long taskId) {
        return jdbc.queryForList("""
                WITH RECURSIVE up AS (
                  SELECT id, parent_id, depth FROM wl_node WHERE id = ?
                  UNION ALL
                  SELECT n.id, n.parent_id, n.depth FROM wl_node n JOIN up ON n.id = up.parent_id)
                SELECT id FROM up ORDER BY depth DESC""", Long.class, taskId);
    }

    @Override
    public void lock(long nodeId) {
        jdbc.queryForList("SELECT 1 FROM wl_progress WHERE node_id = ? FOR UPDATE", Integer.class, nodeId);
    }

    @Override
    public List<Child> childrenOf(long nodeId) {
        return jdbc.query("""
                SELECT c.weight, COALESCE(p.percent, 0) FROM wl_node c LEFT JOIN wl_progress p ON p.node_id = c.id
                WHERE c.parent_id = ?""", (rs, i) -> new Child(rs.getBigDecimal(1), rs.getBigDecimal(2)), nodeId);
    }

    @Override
    public void write(long nodeId, BigDecimal percent) {
        jdbc.update("""
                INSERT INTO wl_progress (node_id, percent) VALUES (?, ?)
                ON CONFLICT (node_id) DO UPDATE SET percent = EXCLUDED.percent""", nodeId, percent);
    }

    // ---- batch

    @Override
    public long recalculateAll() {
        Long items = jdbc.queryForObject("SELECT count(*) FROM work_item", Long.class);
        jdbc.execute("TRUNCATE wl_batch");
        int written = jdbc.update("""
                INSERT INTO wl_batch (node_id, percent)
                SELECT t.id, COALESCE(a.p, 0)
                FROM wl_node t
                LEFT JOIN (SELECT task_id, ROUND(SUM(COALESCE(progress, 0)) / COUNT(*), 6) AS p
                           FROM work_item WHERE active GROUP BY task_id) a ON a.task_id = t.id
                WHERE NOT EXISTS (SELECT 1 FROM wl_node c WHERE c.parent_id = t.id)""");
        Integer maxDepth = jdbc.queryForObject("SELECT max(depth) FROM wl_node", Integer.class);
        for (int d = maxDepth == null ? -1 : maxDepth; d >= 0; d--) {
            written += jdbc.update("""
                    INSERT INTO wl_batch (node_id, percent)
                    SELECT p.id, CASE WHEN SUM(COALESCE(c.weight, 0)) = 0 THEN 0
                                      ELSE ROUND(SUM(COALESCE(c.weight, 0) * b.percent) / SUM(COALESCE(c.weight, 0)), 6) END
                    FROM wl_node p JOIN wl_node c ON c.parent_id = p.id JOIN wl_batch b ON b.node_id = c.id
                    WHERE p.depth = ?
                    GROUP BY p.id""", d);
        }
        lastRowsWritten = written;
        return items == null ? 0 : items;
    }

    @Override
    public int rowsWritten() {
        return lastRowsWritten;
    }

    @Override
    public int copyBatchToIncremental() {
        jdbc.execute("TRUNCATE wl_progress");
        return jdbc.update("INSERT INTO wl_progress (node_id, percent) SELECT node_id, percent FROM wl_batch");
    }

    @Override
    public long mismatches() {
        Long n = jdbc.queryForObject("""
                SELECT count(*) FROM wl_node n
                LEFT JOIN wl_batch b ON b.node_id = n.id LEFT JOIN wl_progress p ON p.node_id = n.id
                WHERE b.percent IS DISTINCT FROM p.percent""", Long.class);
        return n == null ? 0 : n;
    }

    // ---- benchmark data (token-protected endpoints)

    /** One connection for the whole script: setseed() only holds within a session. */
    @Override
    public void reseed(int min, int max) {
        String script;
        try {
            script = new ClassPathResource("progress/seed-workload.sql").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String sql = script.replaceAll("(?m)^--.*\\n", "")
                .replace(":min", Integer.toString(min)).replace(":max", Integer.toString(max));
        jdbc.execute((ConnectionCallback<Void>) con -> {
            try (Statement st = con.createStatement()) {
                for (String statement : sql.split(";\\s*\\n")) {
                    if (!statement.isBlank()) st.execute(statement.strip());
                }
            }
            return null;
        });
    }

    @Override
    public long leafTasks() {
        return jdbc.queryForObject("SELECT count(*) FROM wl_node n WHERE NOT EXISTS (SELECT 1 FROM wl_node c WHERE c.parent_id = n.id)",
                Long.class);
    }

    @Override
    public long workItems() {
        return jdbc.queryForObject("SELECT count(*) FROM work_item", Long.class);
    }

    @Override
    public long taskOf(long itemId) {
        return taskOf(jdbc.queryForList("SELECT task_id FROM work_item WHERE id = ?", Long.class, itemId), itemId);
    }

    @Override
    public List<Long> itemsOfTask(long taskId) {
        return jdbc.queryForList("SELECT id FROM work_item WHERE task_id = ? ORDER BY id", Long.class, taskId);
    }

    @Override
    public List<Long> itemsUnder(long parentNodeId) {
        return jdbc.queryForList("SELECT w.id FROM work_item w JOIN wl_node t ON t.id = w.task_id WHERE t.parent_id = ? ORDER BY w.id",
                Long.class, parentNodeId);
    }
}
