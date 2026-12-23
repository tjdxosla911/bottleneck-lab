package dev.m3.lab.progress.domain;

import dev.m3.lab.progress.domain.ProgressResult.Measured;
import dev.m3.lab.progress.domain.ProgressResult.NotMeasured;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The rules, driven entirely by a {@link ProgressPolicy}. No framework, no database: unit-testable as is. */
public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    public static ProgressResult leaf(WbsNode node, StatusMapping mapping, ProgressPolicy policy) {
        var category = mapping.categoryOf(node.statusName());
        if (category.isEmpty()) {
            return new NotMeasured("상태 '" + node.statusName() + "'의 분류 지정 필요", 1);
        }
        Double weight = policy.weighting() == Weighting.EQUAL ? Double.valueOf(1.0) : node.plannedHours();
        if (weight == null || weight <= 0) {
            return new NotMeasured("계획 공수 입력 필요", 1);
        }
        StatusCategory c = category.get();
        if (c == StatusCategory.DONE && policy.doneIsFull()) {
            return new Measured(100, weight, 0);
        }
        if (c == StatusCategory.TODO && node.progress() == null) {
            return new Measured(0, weight, 0);
        }
        if (node.progress() == null) {
            return new NotMeasured("진척률 입력 필요", 1);
        }
        return new Measured(clamp(node.progress()), weight, 0);
    }

    /** A parent is the weighted average of its measurable children; the rest are counted and carried up. */
    public static ProgressResult rollup(List<ProgressResult> children, ProgressPolicy policy) {
        double weightSum = 0;
        double weighted = 0;
        int unmeasured = 0;
        for (ProgressResult child : children) {
            unmeasured += child.unmeasured();
            if (child instanceof Measured m) {
                weightSum += m.weight();
                weighted += m.percent() * m.weight();
            }
        }
        if (weightSum == 0) {
            return new NotMeasured("하위 업무 모두 계산 대기", unmeasured);
        }
        double weight = policy.weighting() == Weighting.EQUAL ? 1.0 : weightSum;
        return new Measured(round1(weighted / weightSum), weight, unmeasured);
    }

    /** Whole tree, children before parents. */
    public static Map<Long, ProgressResult> tree(List<WbsNode> nodes, StatusMapping mapping, ProgressPolicy policy) {
        Map<Long, List<WbsNode>> children = new HashMap<>();
        List<WbsNode> roots = new ArrayList<>();
        for (WbsNode n : nodes) {
            if (n.parentId() == null) {
                roots.add(n);
            } else {
                children.computeIfAbsent(n.parentId(), k -> new ArrayList<>()).add(n);
            }
        }
        Map<Long, ProgressResult> out = new HashMap<>(nodes.size() * 2);
        for (WbsNode root : roots) {
            visit(root, children, mapping, policy, out);
        }
        return out;
    }

    private static ProgressResult visit(WbsNode node, Map<Long, List<WbsNode>> children, StatusMapping mapping,
                                        ProgressPolicy policy, Map<Long, ProgressResult> out) {
        List<WbsNode> kids = children.get(node.id());
        ProgressResult result;
        if (kids == null) {
            result = leaf(node, mapping, policy);
        } else {
            List<ProgressResult> results = new ArrayList<>(kids.size());
            for (WbsNode kid : kids) {
                results.add(visit(kid, children, mapping, policy, out));
            }
            result = rollup(results, policy);
        }
        out.put(node.id(), result);
        return result;
    }

    private static double clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
