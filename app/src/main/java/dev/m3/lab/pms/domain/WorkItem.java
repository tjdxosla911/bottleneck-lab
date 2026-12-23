package dev.m3.lab.pms.domain;

/** parentId: the work item this one traces back to (null = linked straight to the WBS task). */
public record WorkItem(long id, long taskId, Long parentId, String type, String title, String assigneeId, String step,
                       boolean rejected) {

    public WorkItem moved(String toStep, boolean rejectedNow) {
        return new WorkItem(id, taskId, parentId, type, title, assigneeId, toStep, rejectedNow);
    }
}
