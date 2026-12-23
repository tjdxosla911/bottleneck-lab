package dev.m3.lab.progress.adapter.in.web;

import dev.m3.lab.global.variant.Variant;
import dev.m3.lab.global.variant.VariantRegistry;
import dev.m3.lab.global.web.AdminTokenGuard;
import dev.m3.lab.progress.application.port.in.RebuildSnapshotUseCase;
import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase;
import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase.Outcome;
import dev.m3.lab.progress.domain.ProgressResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Benchmark endpoints. Token-protected: a BEFORE save rewrites 100k rows. */
@RestController
@RequestMapping("/lab/progress")
public class ProgressLabController {

    private final VariantRegistry<RecalculateProgressUseCase> recalc;
    private final RebuildSnapshotUseCase rebuild;
    private final AdminTokenGuard guard;

    public ProgressLabController(List<RecalculateProgressUseCase> recalc, RebuildSnapshotUseCase rebuild, AdminTokenGuard guard) {
        this.recalc = new VariantRegistry<>(recalc);
        this.rebuild = rebuild;
        this.guard = guard;
    }

    /** An assignee saves one task; the response says how much work that save caused. */
    @PostMapping("/{variant}/tasks/{taskId}")
    public ResponseEntity<Map<String, Object>> save(@PathVariable Variant variant, @PathVariable long taskId,
                                                    @RequestParam int progress,
                                                    @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        long t0 = System.nanoTime();
        Outcome o = recalc.get(variant).save(taskId, progress);
        return ResponseEntity.ok(body(variant.key(), t0, o));
    }

    /** The nightly batch, on demand. */
    @PostMapping("/projects/{projectId}/rebuild")
    public ResponseEntity<Map<String, Object>> rebuild(@PathVariable long projectId,
                                                       @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        long t0 = System.nanoTime();
        Outcome o = rebuild.rebuild(projectId);
        return ResponseEntity.ok(body("rebuild", t0, o));
    }

    private static Map<String, Object> body(String kind, long t0, Outcome o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("variant", kind);
        m.put("ms", Math.round((System.nanoTime() - t0) / 10_000.0) / 100.0);
        m.put("nodesRead", o.nodesRead());
        m.put("rowsWritten", o.rowsWritten());
        // A save that did not recalculate says so; it never reports a made-up 0%.
        m.put("rootReflected", o.root().isPresent());
        o.root().ifPresent(root -> {
            if (root instanceof ProgressResult.Measured r) {
                m.put("rootPercent", r.percent());
            }
            m.put("rootUnmeasured", root.unmeasured());
        });
        return m;
    }
}
