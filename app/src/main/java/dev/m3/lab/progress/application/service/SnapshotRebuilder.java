package dev.m3.lab.progress.application.service;

import dev.m3.lab.progress.application.port.in.RebuildSnapshotUseCase;
import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase;
import dev.m3.lab.progress.application.port.out.LoadWbsPort;
import dev.m3.lab.progress.application.port.out.PolicyPort;
import dev.m3.lab.progress.application.port.out.ProjectLockPort;
import dev.m3.lab.progress.application.port.out.SnapshotPort;
import dev.m3.lab.progress.domain.ProgressCalculator;
import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.ProgressResult;
import dev.m3.lab.progress.domain.WbsNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Loads the whole project, calculates every node, upserts every snapshot row. */
@Service
public class SnapshotRebuilder implements RebuildSnapshotUseCase {

    private final LoadWbsPort wbs;
    private final PolicyPort policies;
    private final SnapshotPort snapshots;
    private final ProjectLockPort lock;

    public SnapshotRebuilder(LoadWbsPort wbs, PolicyPort policies, SnapshotPort snapshots, ProjectLockPort lock) {
        this.wbs = wbs;
        this.policies = policies;
        this.snapshots = snapshots;
        this.lock = lock;
    }

    @Override
    @Transactional
    public RecalculateProgressUseCase.Outcome rebuild(long projectId) {
        lock.lock(projectId);
        Rebuilt r = rebuildLocked(projectId);
        return new RecalculateProgressUseCase.Outcome(r.nodesRead(), r.rowsWritten(), java.util.Optional.of(r.root()));
    }

    /** Caller holds the project lock inside its transaction. */
    Rebuilt rebuildLocked(long projectId) {
        List<WbsNode> nodes = wbs.loadProject(projectId);
        ProgressPolicy policy = policies.activePolicy(projectId);
        Map<Long, ProgressResult> results = ProgressCalculator.tree(nodes, policies.mapping(projectId), policy);
        int written = snapshots.saveAll(results, ProgressClock.today(), policy.version());
        WbsNode root = nodes.stream().filter(n -> n.parentId() == null).findFirst().orElseThrow();
        return new Rebuilt(nodes.size(), written, results.get(root.id()));
    }

    record Rebuilt(int nodesRead, int rowsWritten, ProgressResult root) {
    }
}
