package dev.m3.lab.query.domain;

import java.util.List;

/**
 * One query to measure, plus the conditions it runs under.
 *
 * @param withoutIndexes indexes that did not exist yet in this situation (dropped inside a rolled-back transaction)
 * @param forceIndex     simulates an index hint: only a plain index scan is allowed (no seq or bitmap scan)
 */
public record Probe(String sql, List<String> withoutIndexes, boolean forceIndex) {

    public Probe {
        withoutIndexes = List.copyOf(withoutIndexes);
        for (String index : withoutIndexes) {
            if (!index.matches("[a-z_]+")) {
                throw new IllegalArgumentException("not an index name: " + index);
            }
        }
    }

    public static Probe of(String sql) {
        return new Probe(sql, List.of(), false);
    }

    public Probe without(String... indexes) {
        return new Probe(sql, List.of(indexes), forceIndex);
    }

    public Probe forcingIndex() {
        return new Probe(sql, withoutIndexes, true);
    }
}
