package dev.m3.lab.progress.application.service;

import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase.Outcome;
import dev.m3.lab.progress.application.port.out.LoadWbsPort;
import dev.m3.lab.progress.application.port.out.PolicyPort;
import dev.m3.lab.progress.application.port.out.ProjectLockPort;
import dev.m3.lab.progress.application.port.out.SnapshotPort;
import dev.m3.lab.progress.application.port.out.UpdateWbsPort;
import dev.m3.lab.progress.domain.DemoWbs;
import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.ProgressResult;
import dev.m3.lab.progress.domain.StatusMapping;
import dev.m3.lab.progress.domain.WbsNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * When does a saved value reach the parents and the total? The services run against in-memory ports.
 * Task 11 (업무 화면, under 개발) goes from empty to 50%.
 */
class SaveReflectionTest {

    static final long TASK = 11, PARENT = 9, ROOT = 1;

    InMemoryProject project;
    SnapshotRebuilder rebuilder;

    @BeforeEach
    void setUp() {
        project = new InMemoryProject(DemoWbs.NODES, DemoWbs.HOURS);
        rebuilder = new SnapshotRebuilder(project, project, project, project);
        rebuilder.rebuild(1);   // the nightly batch has run
    }

    @Test
    void before_save_records_the_value_and_leaves_every_snapshot_as_it_was() {
        Map<Long, ProgressResult> previous = new HashMap<>(project.snapshots);

        Outcome o = new RecordOnlySaveService(project).save(TASK, 50);

        assertThat(o.root()).isEmpty();
        assertThat(o.rowsWritten()).isZero();
        assertThat(project.nodes.get(TASK).progress()).isEqualTo(50);
        assertThat(project.snapshots).isEqualTo(previous);
        assertThat(project.locks).isEqualTo(1);   // only the rebuild in setUp took the lock

        rebuilder.rebuild(1);

        assertThat(project.snapshots.get(TASK)).isNotEqualTo(previous.get(TASK));
        assertThat(project.snapshots.get(PARENT)).isNotEqualTo(previous.get(PARENT));
        assertThat(project.snapshots.get(ROOT)).isNotEqualTo(previous.get(ROOT));
    }

    @Test
    void after_save_moves_the_task_its_parent_and_the_total_at_once() {
        Map<Long, ProgressResult> previous = new HashMap<>(project.snapshots);

        Outcome o = new IncrementalRecalculationService(project, project, project, project, project, rebuilder).save(TASK, 50);

        assertThat(project.snapshots.get(TASK)).isNotEqualTo(previous.get(TASK));
        assertThat(project.snapshots.get(PARENT)).isNotEqualTo(previous.get(PARENT));
        assertThat(project.snapshots.get(ROOT)).isNotEqualTo(previous.get(ROOT));
        assertThat(o.root()).contains(project.snapshots.get(ROOT));
        assertThat(o.rowsWritten()).isEqualTo(3);   // task, 개발, 시스템 구축

        Map<Long, ProgressResult> incremental = new HashMap<>(project.snapshots);
        rebuilder.rebuild(1);
        assertThat(project.snapshots).isEqualTo(incremental);
    }

    /** One project, one day. Implements every out port the services need. */
    static final class InMemoryProject implements LoadWbsPort, UpdateWbsPort, PolicyPort, SnapshotPort, ProjectLockPort {

        final Map<Long, WbsNode> nodes = new LinkedHashMap<>();
        final Map<Long, ProgressResult> snapshots = new HashMap<>();
        final ProgressPolicy policy;
        int locks;

        InMemoryProject(List<WbsNode> seed, ProgressPolicy policy) {
            seed.forEach(n -> nodes.put(n.id(), n));
            this.policy = policy;
        }

        @Override public List<WbsNode> loadProject(long projectId) { return List.copyOf(nodes.values()); }
        @Override public Optional<WbsNode> load(long nodeId) { return Optional.ofNullable(nodes.get(nodeId)); }
        @Override public long projectIdOf(long nodeId) { return 1; }
        @Override public String projectName(long projectId) { return "demo"; }

        @Override
        public List<ChildSnapshot> childrenWithSnapshot(long parentId, LocalDate baseDate) {
            return nodes.values().stream().filter(n -> Long.valueOf(parentId).equals(n.parentId()))
                    .map(n -> new ChildSnapshot(n.id(), Optional.ofNullable(snapshots.get(n.id())))).toList();
        }

        @Override
        public void updateProgress(long nodeId, int progress) {
            WbsNode n = nodes.get(nodeId);
            nodes.put(nodeId, new WbsNode(n.id(), n.parentId(), n.code(), n.sortKey(), n.name(), n.statusName(),
                    progress, n.plannedHours(), n.manualWeight()));
        }

        @Override public ProgressPolicy activePolicy(long projectId) { return policy; }
        @Override public List<ProgressPolicy> allPolicies() { return List.of(policy); }
        @Override public StatusMapping mapping(long projectId) { return DemoWbs.MAPPING; }

        @Override
        public int saveAll(Map<Long, ProgressResult> results, LocalDate baseDate, int policyVersion) {
            snapshots.putAll(results);
            return results.size();
        }

        @Override
        public void save(long nodeId, ProgressResult result, LocalDate baseDate, int policyVersion) {
            snapshots.put(nodeId, result);
        }

        @Override public void lock(long projectId) { locks++; }
    }
}
