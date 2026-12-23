package dev.m3.lab.pms.domain;

import java.util.List;

/** Task = plain average of its work items' step progress; above = manual-weight average. Empty gives 0. */
public final class Rollup {

    public record Weighted(double weight, double percent) { }

    private Rollup() { }

    public static double task(List<Integer> itemProgress) {
        return itemProgress.isEmpty() ? 0 : itemProgress.stream().mapToInt(Integer::intValue).average().orElse(0);
    }

    public static double parent(List<Weighted> children) {
        double w = children.stream().mapToDouble(Weighted::weight).sum();
        return w == 0 ? 0 : children.stream().mapToDouble(c -> c.weight() * c.percent()).sum() / w;
    }
}
