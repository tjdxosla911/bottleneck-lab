package dev.m3.lab.progress.application.service;

import dev.m3.lab.global.variant.Variant;
import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase;
import dev.m3.lab.progress.application.port.out.LoadWbsPort;
import dev.m3.lab.progress.application.port.out.ProjectLockPort;
import dev.m3.lab.progress.application.port.out.UpdateWbsPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BEFORE: one task saved, the whole project recalculated and rewritten. Cost grows with the project, not the change. */
@Service
public class FullRecalculationService implements RecalculateProgressUseCase {

    private final LoadWbsPort wbs;
    private final UpdateWbsPort update;
    private final ProjectLockPort lock;
    private final SnapshotRebuilder rebuilder;

    public FullRecalculationService(LoadWbsPort wbs, UpdateWbsPort update, ProjectLockPort lock, SnapshotRebuilder rebuilder) {
        this.wbs = wbs;
        this.update = update;
        this.lock = lock;
        this.rebuilder = rebuilder;
    }

    @Override
    public Variant variant() {
        return Variant.BEFORE;
    }

    @Override
    @Transactional
    public Outcome save(long taskId, int progress) {
        long projectId = wbs.projectIdOf(taskId);
        lock.lock(projectId);
        update.updateProgress(taskId, progress);
        SnapshotRebuilder.Rebuilt r = rebuilder.rebuildLocked(projectId);
        return new Outcome(r.nodesRead(), r.rowsWritten(), r.root());
    }
}
