package dev.m3.lab.progress.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BEFORE: the calculation as it typically lives in legacy code.
 * <ul>
 *   <li>Every node, parents included, carries a weight a person typed in; a parent's own weight is what it
 *       contributes upward, never the sum of its children.</li>
 *   <li>Parent = Σ(child progress × child weight) ÷ Σ(child weight), rounded to one decimal.</li>
 *   <li>The status name "완료" is hardcoded as 100%.</li>
 *   <li>Empty weight → 0, empty progress → 0%, weight sum 0 → 0%.</li>
 * </ul>
 * The weights are input data; what is fixed in code is the method. It always returns a number, which is exactly
 * the problem: nobody can tell which numbers rest on empty inputs.
 */
public final class HardcodedProgressCalculator {

    private HardcodedProgressCalculator() {
    }

    public static Map<Long, Double> tree(List<WbsNode> nodes) {
        Map<Long, List<WbsNode>> children = new HashMap<>();
        WbsNode root = null;
        for (WbsNode n : nodes) {
            if (n.parentId() == null) {
                root = n;
            } else {
                children.computeIfAbsent(n.parentId(), k -> new ArrayList<>()).add(n);
            }
        }
        Map<Long, Double> out = new HashMap<>();
        if (root != null) {
            visit(root, children, out);
        }
        return out;
    }

    private static double visit(WbsNode node, Map<Long, List<WbsNode>> children, Map<Long, Double> out) {
        List<WbsNode> kids = children.get(node.id());
        double value;
        if (kids == null) {
            value = "완료".equals(node.statusName()) ? 100 : nvl(node.progress());
        } else {
            double sum = 0;
            double weights = 0;
            for (WbsNode kid : kids) {
                double w = nvl(kid.manualWeight());
                sum += visit(kid, children, out) * w;
                weights += w;
            }
            value = weights == 0 ? 0 : Math.round(sum / weights * 10) / 10.0;
        }
        out.put(node.id(), value);
        return value;
    }

    private static double nvl(Number n) {
        return n == null ? 0 : n.doubleValue();
    }
}
