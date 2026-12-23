package dev.m3.lab.pms.application.port.in;

public interface MoveWorkItemUseCase {

    /** Throws TransitionDenied when the rules say no. */
    Moved move(long itemId, String memberId, String transitionId);

    record Moved(String itemTitle, String label, String fromStep, String toStep, String taskName,
                 double taskBefore, double taskAfter, double projectBefore, double projectAfter) { }
}
