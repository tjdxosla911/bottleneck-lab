package dev.m3.lab.progress.application.port.out;

import dev.m3.lab.progress.domain.ProgressResult;
import dev.m3.lab.progress.domain.WbsNode;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoadWbsPort {

    List<WbsNode> loadProject(long projectId);

    Optional<WbsNode> load(long nodeId);

    long projectIdOf(long nodeId);

    String projectName(long projectId);

    /** The children of one node with their snapshot for the given day (empty if not yet calculated). */
    List<ChildSnapshot> childrenWithSnapshot(long parentId, LocalDate baseDate);

    record ChildSnapshot(long nodeId, Optional<ProgressResult> snapshot) {
    }
}
