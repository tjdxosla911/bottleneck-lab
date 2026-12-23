package dev.m3.lab.progress.adapter.in.web;

import dev.m3.lab.global.web.AdminTokenGuard;
import dev.m3.lab.progress.application.port.in.ManageWorkloadDataUseCase;
import dev.m3.lab.progress.application.port.in.RecalculateWorkloadUseCase;
import dev.m3.lab.progress.application.port.in.SaveWorkItemUseCase;
import dev.m3.lab.progress.application.port.in.SaveWorkItemUseCase.Change;
import dev.m3.lab.progress.application.port.in.SaveWorkItemUseCase.Locking;
import dev.m3.lab.progress.application.port.in.SaveWorkItemUseCase.Outcome;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

/** Scale run endpoints (linked work items). Token-protected: the batch reads millions of rows. */
@RestController
@RequestMapping("/lab/progress/workload")
public class WorkloadLabController {

    private final SaveWorkItemUseCase save;
    private final RecalculateWorkloadUseCase batch;
    private final ManageWorkloadDataUseCase data;
    private final AdminTokenGuard guard;

    public WorkloadLabController(SaveWorkItemUseCase save, RecalculateWorkloadUseCase batch, ManageWorkloadDataUseCase data,
                                 AdminTokenGuard guard) {
        this.save = save;
        this.batch = batch;
        this.data = data;
        this.guard = guard;
    }

    @PostMapping("/items/{itemId}")
    public ResponseEntity<Map<String, Object>> setProgress(@PathVariable long itemId, @RequestParam(required = false) BigDecimal progress,
                                                           @RequestParam(defaultValue = "path") String lock,
                                                           @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return saved(token, lock, new Change.SetProgress(itemId, progress));
    }

    @PostMapping("/items/{itemId}/deactivate")
    public ResponseEntity<Map<String, Object>> deactivate(@PathVariable long itemId,
                                                          @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return saved(token, "path", new Change.Deactivate(itemId));
    }

    @PostMapping("/tasks/{taskId}/items")
    public ResponseEntity<Map<String, Object>> add(@PathVariable long taskId, @RequestParam(required = false) BigDecimal progress,
                                                   @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return saved(token, "path", new Change.Add(taskId, progress));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable long itemId,
                                                      @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return saved(token, "path", new Change.Delete(itemId));
    }

    /** BEFORE: the full recalculation, on demand. */
    @PostMapping("/batch")
    public ResponseEntity<Map<String, Object>> recalculateAll(@RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> {
            long t0 = System.nanoTime();
            var o = batch.recalculateAll();
            Map<String, Object> m = timed(t0);
            m.put("itemsRead", o.itemsRead());
            m.put("rowsWritten", o.rowsWritten());
            return m;
        });
    }

    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> start(@RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> Map.of("rows", batch.startIncrementalFromBatch()));
    }

    @GetMapping("/mismatches")
    public ResponseEntity<Map<String, Object>> mismatches(@RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> Map.of("mismatches", batch.mismatches()));
    }

    // ---- benchmark data (bench/RunWorkload.java)

    @PostMapping("/seed")
    public ResponseEntity<Map<String, Object>> seed(@RequestParam int min, @RequestParam int max,
                                                    @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> {
            long t0 = System.nanoTime();
            var size = data.reseed(min, max);
            Map<String, Object> m = timed(t0);
            m.put("tasks", size.tasks());
            m.put("workItems", size.workItems());
            return m;
        });
    }

    @GetMapping("/size")
    public ResponseEntity<Map<String, Object>> size(@RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> {
            var size = data.size();
            return Map.of("tasks", size.tasks(), "workItems", size.workItems());
        });
    }

    @GetMapping("/items/{itemId}/task")
    public ResponseEntity<Map<String, Object>> taskOf(@PathVariable long itemId,
                                                      @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> Map.of("taskId", data.taskOf(itemId)));
    }

    @GetMapping("/tasks/{taskId}/items")
    public ResponseEntity<Map<String, Object>> itemsOfTask(@PathVariable long taskId,
                                                           @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> Map.of("ids", data.itemsOfTask(taskId)));
    }

    @GetMapping("/groups/{parentNodeId}/items")
    public ResponseEntity<Map<String, Object>> itemsUnder(@PathVariable long parentNodeId,
                                                          @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guarded(token, () -> Map.of("ids", data.itemsUnder(parentNodeId)));
    }

    private ResponseEntity<Map<String, Object>> saved(String token, String lock, Change change) {
        Locking locking = "none".equals(lock) ? Locking.NONE : Locking.PATH;
        return guarded(token, () -> {
            long t0 = System.nanoTime();
            Outcome o = save.save(change, locking);
            Map<String, Object> m = timed(t0);
            m.put("taskId", o.taskId());
            m.put("itemsRead", o.itemsRead());
            m.put("nodesRead", o.nodesRead());
            m.put("rowsWritten", o.rowsWritten());
            m.put("rootPercent", o.rootPercent());
            return m;
        });
    }

    private ResponseEntity<Map<String, Object>> guarded(String token, Supplier<Map<String, Object>> work) {
        if (!guard.allows(token)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            return ResponseEntity.ok(work.get());
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    private static Map<String, Object> timed(long t0) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ms", Math.round((System.nanoTime() - t0) / 10_000.0) / 100.0);
        return m;
    }
}
