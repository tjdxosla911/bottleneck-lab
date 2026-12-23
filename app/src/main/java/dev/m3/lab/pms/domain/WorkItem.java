package dev.m3.lab.pms.domain;

public record WorkItem(long id, long taskId, String type, String title, String assigneeId, String step, boolean rejected) {

    public WorkItem moved(String toStep, boolean rejectedNow) {
        return new WorkItem(id, taskId, type, title, assigneeId, toStep, rejectedNow);
    }
}
