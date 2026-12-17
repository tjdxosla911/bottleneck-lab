package dev.m3.lab.query.adapter.out.persistence;

import dev.m3.lab.query.application.port.out.ExplainPort;
import dev.m3.lab.query.domain.PlanSummary;
import dev.m3.lab.query.domain.Probe;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Runs {@code EXPLAIN (ANALYZE, BUFFERS)}: the query really executes, so the times are real.
 * Everything happens in a transaction that is always rolled back, which is how
 * "the index did not exist yet" is reproduced: PostgreSQL DDL is transactional.
 */
@Component
class PostgresExplainAdapter implements ExplainPort {

    private final EntityManager em;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;

    PostgresExplainAdapter(EntityManager em, PlatformTransactionManager txManager, ObjectMapper mapper) {
        this.em = em;
        this.tx = new TransactionTemplate(txManager);
        this.mapper = mapper;
    }

    @Override
    public PlanSummary explain(Probe probe) {
        return tx.execute(status -> {
            status.setRollbackOnly();
            String json = em.unwrap(Session.class).doReturningWork(conn -> {
                try (Statement st = conn.createStatement()) {
                    for (String index : probe.withoutIndexes()) {
                        st.execute("DROP INDEX " + index);
                    }
                    if (probe.forceIndex()) {
                        // what an index hint does: walk the index row by row, no seq/bitmap scan allowed
                        st.execute("SET LOCAL enable_seqscan = off");
                        st.execute("SET LOCAL enable_bitmapscan = off");
                    }
                    try (ResultSet rs = st.executeQuery("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) " + probe.sql())) {
                        rs.next();
                        return rs.getString(1);
                    }
                }
            });
            return parse(json);
        });
    }

    private PlanSummary parse(String json) {
        JsonNode root = mapper.readTree(json).get(0);
        JsonNode plan = root.get("Plan");
        List<String> scans = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        walk(plan, 0, scans, lines);
        return new PlanSummary(
                root.get("Execution Time").asDouble(),
                root.get("Planning Time").asDouble(),
                scans,
                plan.path("Actual Rows").asLong(),
                plan.path("Shared Hit Blocks").asLong(),
                plan.path("Shared Read Blocks").asLong(),
                lines);
    }

    private static void walk(JsonNode node, int depth, List<String> scans, List<String> lines) {
        String type = node.get("Node Type").asString();
        String target = node.has("Index Name") ? " using " + node.get("Index Name").asString()
                : node.has("Relation Name") ? " on " + node.get("Relation Name").asString() : "";
        lines.add("  ".repeat(depth) + (depth > 0 ? "-> " : "") + type + target
                + String.format(Locale.ROOT, "  (rows=%d, %.2f ms)",
                node.path("Actual Rows").asLong(), node.path("Actual Total Time").asDouble()));
        if (type.contains("Scan")) {
            scans.add(type + target);
        }
        for (JsonNode child : node.path("Plans")) {
            walk(child, depth + 1, scans, lines);
        }
    }
}
