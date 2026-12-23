package dev.m3.lab.progress.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Progress from linked work items, at 6 decimals HALF_UP on every level.
 * <ul>
 *   <li>Task = sum of active items' progress / number of active items. Not started (no value) counts as 0
 *       and stays in the count; inactive items leave both. No active item: 0.</li>
 *   <li>Above a task = Σ(weight × child) / Σweight with the manual weight; missing weight is 0; Σweight 0 gives 0.</li>
 * </ul>
 * Simplified: an item's own progress is one stored value here (a product may first average it per assignee).
 */
public final class WorkItemRollup {

    public static final int SCALE = 6;

    public record Item(BigDecimal progress, boolean active) { }

    public record Child(BigDecimal weight, BigDecimal percent) { }

    private WorkItemRollup() { }

    public static BigDecimal task(List<Item> items) {
        BigDecimal sum = BigDecimal.ZERO;
        long count = 0;
        for (Item i : items) {
            if (!i.active()) continue;
            if (i.progress() != null) sum = sum.add(i.progress());
            count++;
        }
        return count == 0 ? zero() : sum.divide(BigDecimal.valueOf(count), SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal parent(List<Child> children) {
        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal weights = BigDecimal.ZERO;
        for (Child c : children) {
            BigDecimal w = c.weight() == null ? BigDecimal.ZERO : c.weight();
            weighted = weighted.add(w.multiply(c.percent()));
            weights = weights.add(w);
        }
        return weights.signum() == 0 ? zero() : weighted.divide(weights, SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE);
    }
}
