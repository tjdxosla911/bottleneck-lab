package dev.m3.lab.progress.domain;

/** One WBS row as stored. Progress and planned hours are typed by people, so either may be empty. */
public record WbsNode(long id, Long parentId, String code, String sortKey, String name,
                      String statusName, Integer progress, Double plannedHours) {

    public int depth() {
        return (int) sortKey.chars().filter(c -> c == '.').count();
    }
}
