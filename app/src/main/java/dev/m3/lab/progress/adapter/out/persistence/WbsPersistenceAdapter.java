package dev.m3.lab.progress.adapter.out.persistence;

import com.querydsl.core.Tuple;
import com.querydsl.jpa.impl.JPAQueryFactory;
import dev.m3.lab.progress.application.port.out.LoadWbsPort;
import dev.m3.lab.progress.application.port.out.PolicyPort;
import dev.m3.lab.progress.application.port.out.ProjectLockPort;
import dev.m3.lab.progress.application.port.out.UpdateWbsPort;
import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.ProgressResult;
import dev.m3.lab.progress.domain.StatusCategory;
import dev.m3.lab.progress.domain.StatusMapping;
import dev.m3.lab.progress.domain.WbsNode;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static dev.m3.lab.progress.adapter.out.persistence.QWbsNodeJpaEntity.wbsNodeJpaEntity;

@Component
class WbsPersistenceAdapter implements LoadWbsPort, UpdateWbsPort, PolicyPort, ProjectLockPort {

    private final JPAQueryFactory queryFactory;
    private final EntityManager em;
    private final WbsNodeJpaRepository nodes;
    private final WbsProjectJpaRepository projects;
    private final ProgressPolicyJpaRepository policyRepo;

    WbsPersistenceAdapter(JPAQueryFactory queryFactory, EntityManager em, WbsNodeJpaRepository nodes,
                          WbsProjectJpaRepository projects, ProgressPolicyJpaRepository policyRepo) {
        this.queryFactory = queryFactory;
        this.em = em;
        this.nodes = nodes;
        this.projects = projects;
        this.policyRepo = policyRepo;
    }

    /** Projection, not entities: 100k managed entities would only cost memory and dirty checking. */
    @Override
    public List<WbsNode> loadProject(long projectId) {
        var n = wbsNodeJpaEntity;
        return queryFactory
                .select(n.id, n.parentId, n.wbsCode, n.sortKey, n.name, n.statusName, n.progress, n.plannedHours, n.manualWeight)
                .from(n)
                .where(n.projectId.eq(projectId))
                .fetch()
                .stream()
                .map(t -> toDomain(t, n))
                .toList();
    }

    private static WbsNode toDomain(Tuple t, QWbsNodeJpaEntity n) {
        return new WbsNode(t.get(n.id), t.get(n.parentId), t.get(n.wbsCode), t.get(n.sortKey), t.get(n.name),
                t.get(n.statusName), t.get(n.progress), toDouble(t.get(n.plannedHours)), toDouble(t.get(n.manualWeight)));
    }

    private static Double toDouble(BigDecimal v) {
        return v == null ? null : v.doubleValue();
    }

    @Override
    public Optional<WbsNode> load(long nodeId) {
        return nodes.findById(nodeId).map(e -> new WbsNode(e.getId(), e.getParentId(), e.getWbsCode(), e.getSortKey(),
                e.getName(), e.getStatusName(), e.getProgress(),
                toDouble(e.getPlannedHours()), toDouble(e.getManualWeight())));
    }

    @Override
    public long projectIdOf(long nodeId) {
        return nodes.findById(nodeId).orElseThrow(() -> new NoSuchElementException("node " + nodeId)).getProjectId();
    }

    @Override
    public String projectName(long projectId) {
        return projects.findById(projectId).orElseThrow().getName();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ChildSnapshot> childrenWithSnapshot(long parentId, LocalDate baseDate) {
        List<Object[]> rows = em.createNativeQuery("""
                SELECT n.id, s.measured, s.percent, s.weight, s.unmeasured, s.reason
                FROM wbs_node n
                LEFT JOIN progress_snapshot s ON s.node_id = n.id AND s.base_date = :d
                WHERE n.parent_id = :p
                """)
                .setParameter("p", parentId)
                .setParameter("d", Date.valueOf(baseDate))
                .getResultList();
        return rows.stream().map(r -> {
            long id = ((Number) r[0]).longValue();
            if (r[1] == null) {
                return new ChildSnapshot(id, Optional.<ProgressResult>empty());
            }
            int unmeasured = ((Number) r[4]).intValue();
            ProgressResult result = (Boolean) r[1]
                    ? new ProgressResult.Measured(((Number) r[2]).doubleValue(), ((Number) r[3]).doubleValue(), unmeasured)
                    : new ProgressResult.NotMeasured((String) r[5], unmeasured);
            return new ChildSnapshot(id, Optional.of(result));
        }).toList();
    }

    @Override
    public void updateProgress(long nodeId, int progress) {
        nodes.findById(nodeId).orElseThrow().changeProgress(progress);
        em.flush();
    }

    @Override
    public ProgressPolicy activePolicy(long projectId) {
        int version = projects.findById(projectId).orElseThrow().getPolicyVersion();
        return policyRepo.findById(version).orElseThrow().toDomain();
    }

    @Override
    public List<ProgressPolicy> allPolicies() {
        return policyRepo.findAllByOrderByVersionAsc().stream().map(ProgressPolicyJpaEntity::toDomain).toList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public StatusMapping mapping(long projectId) {
        List<Object[]> rows = em.createNativeQuery("SELECT status_name, category FROM status_mapping WHERE project_id = :p")
                .setParameter("p", projectId)
                .getResultList();
        Map<String, StatusCategory> byName = new HashMap<>();
        rows.forEach(r -> byName.put((String) r[0], StatusCategory.valueOf((String) r[1])));
        return new StatusMapping(byName);
    }

    /** Transaction-scoped advisory lock: released on commit or rollback, nothing to clean up. */
    @Override
    public void lock(long projectId) {
        em.createNativeQuery("SELECT pg_advisory_xact_lock(4, CAST(:p AS int))")
                .setParameter("p", projectId)
                .getSingleResult();
    }
}
