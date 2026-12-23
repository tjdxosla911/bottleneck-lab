package dev.m3.lab.progress.application.service;

import dev.m3.lab.progress.application.port.in.ExplainProgressUseCase;
import dev.m3.lab.progress.application.port.in.ProgressReport;
import dev.m3.lab.progress.application.port.out.LoadWbsPort;
import dev.m3.lab.progress.application.port.out.PolicyPort;
import dev.m3.lab.progress.domain.HardcodedProgressCalculator;
import dev.m3.lab.progress.domain.ProgressCalculator;
import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.ProgressResult;
import dev.m3.lab.progress.domain.StatusMapping;
import dev.m3.lab.progress.domain.WbsNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only: the same WBS under the hardcoded calculation and under each published policy. */
@Service
public class ExplainProgressService implements ExplainProgressUseCase {

    private static final int MAX_NODES = 500;

    private final LoadWbsPort wbs;
    private final PolicyPort policies;

    public ExplainProgressService(LoadWbsPort wbs, PolicyPort policies) {
        this.wbs = wbs;
        this.policies = policies;
    }

    @Override
    @Transactional(readOnly = true)
    public ProgressReport explain(long projectId) {
        List<WbsNode> nodes = wbs.loadProject(projectId);
        if (nodes.size() > MAX_NODES) {
            throw new IllegalArgumentException("explain is for small projects; " + nodes.size() + " nodes");
        }
        nodes = nodes.stream().sorted(Comparator.comparing(WbsNode::sortKey)).toList();
        StatusMapping mapping = policies.mapping(projectId);
        List<ProgressPolicy> all = policies.allPolicies();
        Map<Long, Double> before = HardcodedProgressCalculator.tree(nodes);
        Map<Integer, Map<Long, ProgressResult>> after = new LinkedHashMap<>();
        for (ProgressPolicy p : all) {
            after.put(p.version(), ProgressCalculator.tree(nodes, mapping, p));
        }
        Set<Long> parents = new HashSet<>();
        nodes.forEach(n -> { if (n.parentId() != null) parents.add(n.parentId()); });

        List<ProgressReport.Row> rows = nodes.stream().map(n -> {
            Map<Integer, ProgressResult> byPolicy = new LinkedHashMap<>();
            after.forEach((v, results) -> byPolicy.put(v, results.get(n.id())));
            boolean leaf = !parents.contains(n.id());
            String category = leaf ? mapping.categoryOf(n.statusName()).map(Enum::name).orElse("") : null;
            return new ProgressReport.Row(n.id(), n.depth(), n.code(), n.name(), leaf, n.statusName(), category,
                    n.progress(), n.plannedHours(), n.manualWeight(), before.get(n.id()), byPolicy);
        }).toList();
        return new ProgressReport(wbs.projectName(projectId), policies.activePolicy(projectId).version(), all, rows);
    }
}
