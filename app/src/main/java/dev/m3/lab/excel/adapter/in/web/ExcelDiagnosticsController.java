package dev.m3.lab.excel.adapter.in.web;

import dev.m3.lab.excel.application.port.in.ExportQueueQuery;
import dev.m3.lab.excel.application.port.in.TaskSummaryQuery;
import dev.m3.lab.global.application.port.in.PoolStatusQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Endpoints the load test samples. Exposes nothing about the host. */
@RestController
@RequestMapping("/lab/excel")
public class ExcelDiagnosticsController {

    private final TaskSummaryQuery summary;
    private final ExportQueueQuery queue;
    private final PoolStatusQuery pool;

    public ExcelDiagnosticsController(TaskSummaryQuery summary, ExportQueueQuery queue, PoolStatusQuery pool) {
        this.summary = summary;
        this.queue = queue;
        this.pool = pool;
    }

    /** Stands in for "any other screen" users open while exports run. */
    @GetMapping("/probe")
    public Map<String, Long> probe() {
        long projectId = ThreadLocalRandom.current().nextLong(1, 201);
        return Map.of("projectId", projectId, "inProgress", summary.countInProgress(projectId));
    }

    @GetMapping("/jvm")
    public Map<String, Object> jvm() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long gcCount = 0;
        long gcMillis = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            gcCount += Math.max(gc.getCollectionCount(), 0);
            gcMillis += Math.max(gc.getCollectionTime(), 0);
        }
        return Map.of("heapUsedMb", heap.getUsed() >> 20, "heapMaxMb", heap.getMax() >> 20,
                "gcCount", gcCount, "gcMillis", gcMillis, "exportsWaiting", queue.waitingExports(),
                "dbWaiting", pool.poolStatus().waiting(),
                "uptimeMs", ManagementFactory.getRuntimeMXBean().getUptime());
    }
}
