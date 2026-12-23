package dev.m3.lab.progress.domain;

/**
 * One WBS row as stored. Progress, planned hours and the manual weight are typed by people, so any may be empty.
 * The manual weight is what the hardcoded BEFORE calculation uses; policies use planned hours.
 */
public record WbsNode(long id, Long parentId, String code, String sortKey, String name,
                      String statusName, Integer progress, Double plannedHours, Double manualWeight) {

    public int depth() {
        return (int) sortKey.chars().filter(c -> c == '.').count();
    }
}
