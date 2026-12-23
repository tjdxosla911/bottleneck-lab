package dev.m3.lab.progress.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BEFORE: the calculation as it typically lives in legacy code.
 * The status name "완료" is hardcoded, empty values are coalesced to 0, and the weighting is fixed in code.
 * It always returns a number, which is exactly the problem: nobody can tell which numbers are guesses.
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
        Map<Long, Double> hours = new HashMap<>();
        if (root != null) {
            visit(root, children, out, hours);
        }
        return out;
    }

    private static void visit(WbsNode node, Map<Long, List<WbsNode>> children, Map<Long, Double> out, Map<Long, Double> hours) {
        List<WbsNode> kids = children.get(node.id());
        if (kids == null) {
            double p = "완료".equals(node.statusName()) ? 100 : nvl(node.progress());
            out.put(node.id(), p);
            hours.put(node.id(), nvl(node.plannedHours()));
            return;
        }
        double sum = 0;
        double h = 0;
        for (WbsNode kid : kids) {
            visit(kid, children, out, hours);
            sum += out.get(kid.id()) * hours.get(kid.id());
            h += hours.get(kid.id());
        }
        out.put(node.id(), h == 0 ? 0 : Math.round(sum / h * 10) / 10.0);
        hours.put(node.id(), h);
    }

    private static double nvl(Number n) {
        return n == null ? 0 : n.doubleValue();
    }
}
