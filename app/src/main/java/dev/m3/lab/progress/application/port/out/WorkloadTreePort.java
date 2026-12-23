package dev.m3.lab.progress.application.port.out;

import dev.m3.lab.progress.domain.WorkItemRollup.Child;

import java.math.BigDecimal;
import java.util.List;

public interface WorkloadTreePort {

    /** The task first, then each ancestor up to the root. */
    List<Long> pathToRoot(long taskId);

    /** Row lock on the node's stored value, held until commit. */
    void lock(long nodeId);

    List<Child> childrenOf(long nodeId);

    void write(long nodeId, BigDecimal percent);
}
